#ifndef MEMMAP2_UNIX_WRAPPER_H
#define MEMMAP2_UNIX_WRAPPER_H

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

int32_t memmap2UnixHostKind(void);
int32_t memmap2UnixLastErrno(void);
int64_t memmap2UnixPageSize(void);
void* memmap2UnixMmap(void* addr, uint64_t len, int32_t prot, int32_t flags, int32_t fd, int64_t offset);
int32_t memmap2UnixMunmap(void* addr, uint64_t len);
int32_t memmap2UnixMsync(void* addr, uint64_t len, int32_t flags);
int32_t memmap2UnixMprotect(void* addr, uint64_t len, int32_t prot);
int32_t memmap2UnixMadvise(void* addr, uint64_t len, int32_t advice);
void* memmap2UnixMremap(void* oldAddr, uint64_t oldSize, uint64_t newSize, int32_t flags);
int32_t memmap2UnixMlock(const void* addr, uint64_t len);
int32_t memmap2UnixMunlock(const void* addr, uint64_t len);
int64_t memmap2UnixFileLen(int32_t fd);
int32_t memmap2UnixOpenPath(const void* path, int32_t openFlags, int32_t mode);
int32_t memmap2UnixCloseFd(int32_t fd);
int32_t memmap2UnixSetFileLen(int32_t fd, uint64_t len);

#ifdef __cplusplus
}
#endif

#endif /* MEMMAP2_UNIX_WRAPPER_H */
