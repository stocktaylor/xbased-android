/*
 * No DSP recompiler on this host (dsp_rec.cpp emits x86-64): the answers
 * that leave the GP to the interpreter (dsp_rec.h).
 */
#include "dsp_rec.h"

bool dsp_rec_run(DSPState *dsp, int cycles) { return false; }
bool dsp_rec_available(DSPState *dsp) { return false; }
void dsp_rec_destroy(DSPState *dsp) {}
void dsp_rec_frame_stats(DSPState *dsp) {}
int dsp_rec_selftest(int programs, uint32_t seed) { return -1; }
