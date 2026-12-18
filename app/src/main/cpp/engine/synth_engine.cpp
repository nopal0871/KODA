#include "synth_engine.h"

#include <algorithm>
#include <cmath>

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

    NoteEvent event;
    while (events_.pop(event)) applyEvent(event);

    for (int32_t i = 0; i < frames; i++) {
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
