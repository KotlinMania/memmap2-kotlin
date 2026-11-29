#ifndef MEMMAP2_WINDOWS_WINDOWS_WRAPPER_H
#define MEMMAP2_WINDOWS_WINDOWS_WRAPPER_H

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

uint32_t memmap2WindowsLastError(void);
void* memmap2WindowsGetCurrentProcess(void);
int32_t memmap2WindowsCloseHandle(void* hObject);
int32_t memmap2WindowsDuplicateHandle(void* hSourceProcessHandle, void* hSourceHandle, void* hTargetProcessHandle, void* lpTargetHandle, uint32_t dwDesiredAccess, int32_t bInheritHandle, uint32_t dwOptions);
void* memmap2WindowsCreateFileMappingW(void* hFile, void* lpFileMappingAttributes, uint32_t flProtect, uint32_t dwMaximumSizeHigh, uint32_t dwMaximumSizeLow, const void* lpName);
int32_t memmap2WindowsFlushFileBuffers(void* hFile);
int32_t memmap2WindowsFlushViewOfFile(const void* lpBaseAddress, uint64_t dwNumberOfBytesToFlush);
int32_t memmap2WindowsUnmapViewOfFile(const void* lpBaseAddress);
void* memmap2WindowsMapViewOfFile(void* hFileMappingObject, uint32_t dwDesiredAccess, uint32_t dwFileOffsetHigh, uint32_t dwFileOffsetLow, uint64_t dwNumberOfBytesToMap);
int32_t memmap2WindowsVirtualProtect(void* lpAddress, uint64_t dwSize, uint32_t flNewProtect, void* lpflOldProtect);
void memmap2WindowsGetSystemInfo(void* lpSystemInfo);
int64_t memmap2WindowsFileLen(void* hFile);
void* memmap2WindowsOpenPath(const void* widePath, int32_t openFlags);
int32_t memmap2WindowsSetFileLen(void* hFile, uint64_t len);

#ifdef __cplusplus
}
#endif

#endif /* MEMMAP2_WINDOWS_WINDOWS_WRAPPER_H */
