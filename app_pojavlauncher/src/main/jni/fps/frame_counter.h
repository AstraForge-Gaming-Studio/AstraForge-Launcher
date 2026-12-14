#ifndef ASTRAFORGE_FRAME_COUNTER_H
#define ASTRAFORGE_FRAME_COUNTER_H
#include <stdint.h>
#define ASTRAFORGE_FRAME_TIME_BUCKETS 101
__attribute__((visibility("default"))) void astraforge_record_frame(void);
__attribute__((visibility("default"))) uint32_t astraforge_frame_count(void);
__attribute__((visibility("default"))) int astraforge_frames_available(void);
__attribute__((visibility("default"))) void astraforge_set_frame_timing(int enabled);
__attribute__((visibility("default"))) uint32_t astraforge_frame_time_bucket(unsigned bucket);
#endif
