#pragma once

#include <atomic>
#include <memory>
#include <mutex>

#include <oboe/Oboe.h>

#include "synth_engine.h"

namespace koda {

/** Plays a SynthEngine through a low-latency Oboe output stream. */
class OboeSink : public oboe::AudioStreamDataCallback,
                 public oboe::AudioStreamErrorCallback {
public:
    // Opens the stream if needed. Safe to call repeatedly. Returns false on failure.
    bool start();
    void stop();

    SynthEngine& engine() { return engine_; }

    // Audio thread.
    oboe::DataCallbackResult onAudioReady(oboe::AudioStream* stream, void* audioData,
                                          int32_t numFrames) override;
    void onErrorAfterClose(oboe::AudioStream* stream, oboe::Result error) override;

private:
    std::mutex mutex_;  // guards stream_ (control threads only, never the audio thread)
    std::shared_ptr<oboe::AudioStream> stream_;
    SynthEngine engine_;
    std::atomic<int32_t> channelCount_{2};
    std::atomic<bool> broken_{false};  // stream died (e.g. headset unplugged)
};

}  // namespace koda
