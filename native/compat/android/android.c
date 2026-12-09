/* xbased on Android: what the core asks of its host beyond the C library. */
#include <sys/prctl.h>

void nc_win_thread_name(const char *name)
{
    prctl(PR_SET_NAME, name, 0, 0, 0);
}

void nc_win_thread_priority(int level)
{
    (void)level;    /* the scheduler's default, as on Linux */
}
