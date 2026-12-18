#include <cmath>
#include <cstdio>
#include <vector>

#include "synth_engine.h"

static int g_failures = 0;

#define CHECK(cond)                                                          \
    do {                                                                     \
        if (!(cond)) {                                                       \
            std::printf("FAIL %s:%d: %s\n", __FILE__, __LINE__, #cond);      \
            g_failures++;                                                    \
        }                                                                    \
    } while (0)

static constexpr double kRate = 48000.0;

static std::vector<float> renderMono(koda::SynthEngine& engine, int frames) {
    std::vector<float> buf(static_cast<size_t>(frames));
    engine.render(buf.data(), frames, 1);
    return buf;
}

static float peak(const std::vector<float>& v) {
    float p = 0.0f;
    for (float s : v) p = std::fmax(p, std::fabs(s));
    return p;
}

static int positiveCrossings(const std::vector<float>& v) {
    int count = 0;
    for (size_t i = 1; i < v.size(); i++) {
        if (v[i - 1] < 0.0f && v[i] >= 0.0f) count++;
    }
    return count;
}

static void testSilenceWithoutEvents() {
    koda::SynthEngine engine(kRate);
    CHECK(peak(renderMono(engine, 1024)) == 0.0f);
    CHECK(engine.activeVoices() == 0);
}

static void testPitchIsA440() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(69, 100);
    renderMono(engine, 4800);  // skip the attack
    auto v = renderMono(engine, 24000);  // 0.5 s -> 220 cycles
    int crossings = positiveCrossings(v);
    CHECK(crossings >= 219 && crossings <= 221);
    CHECK(peak(v) > 0.05f);
}

static void testAttackHasNoClick() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(60, 127);
    auto v = renderMono(engine, 64);
    CHECK(std::fabs(v[0]) < 0.01f);
}

static void testReleaseFadesToSilence() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(60, 100);
    renderMono(engine, 4800);
    CHECK(engine.activeVoices() == 1);
    engine.noteOff(60);
    renderMono(engine, 9600);  // 200 ms, longer than the 80 ms release
    CHECK(engine.activeVoices() == 0);
    CHECK(peak(renderMono(engine, 512)) == 0.0f);
}

static void testVelocityScalesLevel() {
    koda::SynthEngine loud(kRate);
    koda::SynthEngine quiet(kRate);
    loud.noteOn(69, 127);
    quiet.noteOn(69, 32);
    renderMono(loud, 4800);
    renderMono(quiet, 4800);
    CHECK(peak(renderMono(loud, 4800)) > 2.0f * peak(renderMono(quiet, 4800)));
}

static void testPolyphonyStealsAndStaysBounded() {
    koda::SynthEngine engine(kRate);
    for (int n = 0; n < 24; n++) engine.noteOn(40 + n, 127);
    auto v = renderMono(engine, 9600);
    CHECK(engine.activeVoices() == koda::SynthEngine::kMaxVoices);
    for (float s : v) {
        CHECK(!std::isnan(s));
        CHECK(s >= -1.0f && s <= 1.0f);
    }
}

static void testRetriggerReusesVoice() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(60, 100);
    engine.noteOn(60, 100);
    engine.noteOn(60, 100);
    renderMono(engine, 256);
    CHECK(engine.activeVoices() == 1);
}

static void testAllNotesOff() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(60, 100);
    engine.noteOn(64, 100);
    renderMono(engine, 4800);
    engine.allNotesOff();
    renderMono(engine, 9600);
    CHECK(engine.activeVoices() == 0);
}

static void testStereoInterleaving() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(69, 100);
    std::vector<float> buf(2 * 512);
    engine.render(buf.data(), 512, 2);
    bool identical = true;
    for (int i = 0; i < 512; i++) identical = identical && buf[2 * i] == buf[2 * i + 1];
    CHECK(identical);
    CHECK(peak(buf) > 0.0f);
}

static void testQueueOverflowDropsInsteadOfBlocking() {
    koda::SynthEngine engine(kRate);
    int accepted = 0;
    for (int i = 0; i < 1000; i++) {
        if (engine.noteOn(60, 100)) accepted++;
    }
    CHECK(accepted == 255);  // capacity 256 holds 255 events
    renderMono(engine, 64);  // draining must not crash
    CHECK(engine.noteOn(60, 100));
}

static void testSampleRateChangeScalesPitch() {
    koda::SynthEngine engine(48000.0);
    engine.setSampleRate(44100.0);
    engine.noteOn(69, 100);
    std::vector<float> warmup(4410);
    engine.render(warmup.data(), 4410, 1);
    std::vector<float> v(22050);  // 0.5 s at 44.1 kHz
    engine.render(v.data(), 22050, 1);
    int crossings = positiveCrossings(v);
    CHECK(crossings >= 219 && crossings <= 221);
}

int main() {
    testSilenceWithoutEvents();
    testPitchIsA440();
    testAttackHasNoClick();
    testReleaseFadesToSilence();
    testVelocityScalesLevel();
    testPolyphonyStealsAndStaysBounded();
    testRetriggerReusesVoice();
    testAllNotesOff();
    testStereoInterleaving();
    testQueueOverflowDropsInsteadOfBlocking();
    testSampleRateChangeScalesPitch();
    if (g_failures == 0) std::printf("All native engine tests passed.\n");
    return g_failures == 0 ? 0 : 1;
}
