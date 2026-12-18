#include "synth_engine.h"

#include <algorithm>
#include <cmath>
#include <cstdint>

namespace koda {

namespace {
constexpr double kTwoPi = 6.283185307179586476925286766559;
constexpr float kAttackSeconds = 0.005f;
constexpr float kReleaseSeconds = 0.08f;
constexpr float kMasterGain = 0.3f;
}  // namespace

SynthEngine::SynthEngine(double sampleRate) : sampleRate_(sampleRate) {
    setSampleRate(sampleRate);
}

void SynthEngine::setSampleRate(double sampleRate) {
    sampleRate_ = sampleRate > 0.0 ? sampleRate : 48000.0;
    attackStep_ = 1.0f / static_cast<float>(kAttackSeconds * sampleRate_);
    releaseStep_ = 1.0f / static_cast<float>(kReleaseSeconds * sampleRate_);
    for (auto& v : voices_) v = Voice{};
}

bool SynthEngine::noteOn(int note, int velocity) {
    NoteEvent e;
    e.type = NoteEvent::Type::On;
    e.note = static_cast<uint8_t>(std::clamp(note, 0, 127));
    e.velocity = static_cast<uint8_t>(std::clamp(velocity, 1, 127));
    return events_.push(e);
}

bool SynthEngine::noteOff(int note) {
    NoteEvent e;
    e.type = NoteEvent::Type::Off;
    e.note = static_cast<uint8_t>(std::clamp(note, 0, 127));
    return events_.push(e);
}

bool SynthEngine::allNotesOff() {
    NoteEvent e;
    e.type = NoteEvent::Type::AllOff;
    return events_.push(e);
}

bool SynthEngine::transportPlay() {
    NoteEvent e;
    e.type = NoteEvent::Type::Play;
    return events_.push(e);
}

bool SynthEngine::transportStop() {
    NoteEvent e;
    e.type = NoteEvent::Type::Stop;
    return events_.push(e);
}

void SynthEngine::setTempo(double bpm) {
    tempo_.store(std::clamp(bpm, 20.0, 400.0), std::memory_order_relaxed);
}

int SynthEngine::setPattern(const int32_t* flatNotes, int noteCount, int32_t lengthTicks) {
    const int published = publishedSlot_.load(std::memory_order_acquire);
    const int active = activeSlot_.load(std::memory_order_acquire);
    int free = 0;
    while (free == published || free == active) free++;
    PatternSlot& slot = slots_[static_cast<size_t>(free)];

    const int32_t length = std::max<int32_t>(lengthTicks, 1);
    slot.lengthTicks = static_cast<uint32_t>(length);
    slot.count = 0;

    int accepted = 0;
    for (int i = 0; flatNotes != nullptr && i < noteCount; i++) {
        const int64_t start = flatNotes[4 * i];
        const int64_t duration = flatNotes[4 * i + 1];
        const int32_t pitch = flatNotes[4 * i + 2];
        const int32_t velocity = flatNotes[4 * i + 3];
        if (start < 0 || start >= length || duration <= 0 || pitch < 0 || pitch > 127) continue;
        if (slot.count + 2 > static_cast<uint32_t>(kMaxPatternEvents)) break;

        const uint32_t end = static_cast<uint32_t>(std::min<int64_t>(start + duration, length));
        PatternEvent on;
        on.tick = static_cast<uint32_t>(start);
        on.type = 1;
        on.note = static_cast<uint8_t>(pitch);
        on.velocity = static_cast<uint8_t>(std::clamp(velocity, 1, 127));
        PatternEvent off = on;
        off.tick = end;
        off.type = 0;
        slot.events[slot.count++] = on;
        slot.events[slot.count++] = off;
        accepted++;
    }
    std::sort(slot.events.begin(), slot.events.begin() + slot.count,
              [](const PatternEvent& a, const PatternEvent& b) {
                  return a.tick != b.tick ? a.tick < b.tick : a.type < b.type;
              });

    publishedSlot_.store(free, std::memory_order_release);
    return accepted;
}

void SynthEngine::onPatternChanged() {
    releaseAll();
    const PatternSlot& slot = slots_[static_cast<size_t>(currentSlot_)];
    if (tickPos_ >= static_cast<double>(slot.lengthTicks)) tickPos_ = 0.0;
    nextEvent_ = 0;
    while (nextEvent_ < slot.count && static_cast<double>(slot.events[nextEvent_].tick) < tickPos_) {
        nextEvent_++;
    }
}

void SynthEngine::advanceSequencer(double ticksPerSample) {
    const PatternSlot& slot = slots_[static_cast<size_t>(currentSlot_)];
    const double length = static_cast<double>(slot.lengthTicks);
    const double next = tickPos_ + ticksPerSample;

    while (nextEvent_ < slot.count && static_cast<double>(slot.events[nextEvent_].tick) < next) {
        const PatternEvent& e = slot.events[nextEvent_++];
        if (e.type == 1) {
            startNote(e.note, e.velocity);
        } else {
            releaseNote(e.note);
        }
    }

    tickPos_ = next;
    if (tickPos_ >= length) {
        tickPos_ = std::fmod(tickPos_, length);
        nextEvent_ = 0;
    }
}

int SynthEngine::activeVoices() const {
    int count = 0;
    for (const auto& v : voices_) {
        if (v.stage != Stage::Idle) count++;
    }
    return count;
}

void SynthEngine::applyEvent(const NoteEvent& event) {
    switch (event.type) {
        case NoteEvent::Type::On: startNote(event.note, event.velocity); break;
        case NoteEvent::Type::Off: releaseNote(event.note); break;
        case NoteEvent::Type::AllOff: releaseAll(); break;
        case NoteEvent::Type::Play:
            playing_ = true;
            tickPos_ = 0.0;
            nextEvent_ = 0;
            break;
        case NoteEvent::Type::Stop:
            playing_ = false;
            tickPos_ = 0.0;
            nextEvent_ = 0;
            releaseAll();
            break;
    }
}

void SynthEngine::startNote(int note, int velocity) {
    Voice* target = nullptr;

    // Retrigger a voice that is already playing this note (no new voice, no click).
    for (auto& v : voices_) {
        if (v.stage != Stage::Idle && v.note == note) {
            target = &v;
            break;
        }
    }
    // Otherwise take a free voice.
    if (target == nullptr) {
        for (auto& v : voices_) {
            if (v.stage == Stage::Idle) {
                target = &v;
                break;
            }
        }
    }
    // Otherwise steal the oldest voice.
    if (target == nullptr) {
        target = &voices_[0];
        for (auto& v : voices_) {
            if (v.age < target->age) target = &v;
        }
    }

    const bool reuse = target->stage != Stage::Idle && target->note == note;
    const double frequency = 440.0 * std::pow(2.0, (note - 69) / 12.0);
    target->note = note;
    target->phaseInc = frequency / sampleRate_;
    target->gain = static_cast<float>(velocity) / 127.0f;
    target->stage = Stage::Attack;
    target->age = ++noteCounter_;
    if (!reuse) {
        target->phase = 0.0;
        target->level = 0.0f;
    }
}

void SynthEngine::releaseNote(int note) {
    for (auto& v : voices_) {
        if (v.note == note && (v.stage == Stage::Attack || v.stage == Stage::Sustain)) {
            v.stage = Stage::Release;
        }
    }
}

void SynthEngine::releaseAll() {
    for (auto& v : voices_) {
        if (v.stage == Stage::Attack || v.stage == Stage::Sustain) v.stage = Stage::Release;
    }
}

void SynthEngine::render(float* out, int32_t frames, int32_t channels) {
    if (out == nullptr || frames <= 0 || channels <= 0) return;

    const int published = publishedSlot_.load(std::memory_order_acquire);
    if (published != currentSlot_) {
        currentSlot_ = published;
        activeSlot_.store(published, std::memory_order_release);
        onPatternChanged();
    }

    NoteEvent event;
    while (events_.pop(event)) applyEvent(event);

    const double ticksPerSample =
        tempo_.load(std::memory_order_relaxed) * kPpq / 60.0 / sampleRate_;

    for (int32_t i = 0; i < frames; i++) {
        if (playing_) advanceSequencer(ticksPerSample);
        float mix = 0.0f;
        for (auto& v : voices_) {
            if (v.stage == Stage::Idle) continue;

            switch (v.stage) {
                case Stage::Attack:
                    v.level += attackStep_;
                    if (v.level >= 1.0f) {
                        v.level = 1.0f;
                        v.stage = Stage::Sustain;
                    }
                    break;
                case Stage::Release:
                    v.level -= releaseStep_;
                    if (v.level <= 0.0f) {
                        v.level = 0.0f;
                        v.stage = Stage::Idle;
                        v.note = -1;
                    }
                    break;
                default: break;
            }
            if (v.stage == Stage::Idle) continue;

            mix += static_cast<float>(std::sin(kTwoPi * v.phase)) * v.level * v.gain;
            v.phase += v.phaseInc;
            if (v.phase >= 1.0) v.phase -= 1.0;
        }

        const float sample = std::clamp(mix * kMasterGain, -1.0f, 1.0f);
        for (int32_t c = 0; c < channels; c++) out[i * channels + c] = sample;
    }
}

}  // namespace koda
