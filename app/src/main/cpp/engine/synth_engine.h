#pragma once

#include <array>
#include <atomic>
#include <cstddef>
#include <cstdint>

namespace koda {

struct NoteEvent {
    enum class Type : uint8_t { On, Off, AllOff };
    Type type = Type::AllOff;
    uint8_t note = 0;
    uint8_t velocity = 0;
};

/**
 * Lock-free single-producer / single-consumer queue. The control thread
 * pushes, the audio thread pops; neither ever blocks or allocates.
 */
template <typename T, size_t N>
class SpscQueue {
    static_assert((N & (N - 1)) == 0, "N must be a power of two");

public:
    bool push(const T& value) {
        const size_t t = tail_.load(std::memory_order_relaxed);
        const size_t next = (t + 1) & (N - 1);
        if (next == head_.load(std::memory_order_acquire)) return false;  // full
        buffer_[t] = value;
        tail_.store(next, std::memory_order_release);
        return true;
    }

    bool pop(T& out) {
        const size_t h = head_.load(std::memory_order_relaxed);
        if (h == tail_.load(std::memory_order_acquire)) return false;  // empty
        out = buffer_[h];
        head_.store((h + 1) & (N - 1), std::memory_order_release);
        return true;
    }

private:
    std::array<T, N> buffer_{};
    std::atomic<size_t> head_{0};
    std::atomic<size_t> tail_{0};
};

/**
 * Small polyphonic sine synth.
 *
 * Threading: noteOn / noteOff / allNotesOff are called from ONE control
 * thread (the UI thread). render() runs on the audio thread and never
 * locks, blocks, or allocates. setSampleRate() must only be called while
 * no audio stream is rendering.
 */
class SynthEngine {
public:
    static constexpr int kMaxVoices = 16;

    explicit SynthEngine(double sampleRate = 48000.0);

    void setSampleRate(double sampleRate);

    // Control thread. Return false if the event queue is full (event dropped).
    bool noteOn(int note, int velocity);
    bool noteOff(int note);
    bool allNotesOff();

    // Audio thread. Writes `frames` interleaved frames of `channels` channels.
    void render(float* out, int32_t frames, int32_t channels);

    int activeVoices() const;

private:
    enum class Stage : uint8_t { Idle, Attack, Sustain, Release };

    struct Voice {
        Stage stage = Stage::Idle;
        int note = -1;
        double phase = 0.0;      // in cycles, 0..1
        double phaseInc = 0.0;   // cycles per sample
        float level = 0.0f;      // envelope 0..1
        float gain = 0.0f;       // from velocity
        uint64_t age = 0;        // note-on order, for voice stealing
    };

    void applyEvent(const NoteEvent& event);
    void startNote(int note, int velocity);
    void releaseNote(int note);
    void releaseAll();

    SpscQueue<NoteEvent, 256> events_;
    std::array<Voice, kMaxVoices> voices_{};
    double sampleRate_;
    float attackStep_ = 0.0f;
    float releaseStep_ = 0.0f;
    uint64_t noteCounter_ = 0;
};

}  // namespace koda
