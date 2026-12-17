# Microkernel Part 4 — Virtual Memory and Cache Management

## Overview
An extension of a Java-based microkernel developed as part of ICSI-412: Operating Systems at the University at Albany, SUNY.

This project builds upon Microkernel Parts 1, 2, and 3 by introducing virtual memory management, physical memory allocation, address translation, multi-level caching, and memory protection.

## Features
- Virtual and physical memory management
- Page-based memory allocation and deallocation
- Virtual-to-physical address translation
- Translation Lookaside Buffer (TLB)
- Three-level cache hierarchy (L1, L2, and L3)
- Fully associative, set-associative, and direct-mapped caches
- Cache eviction and writeback
- Memory access validation and protection
- Process termination following invalid memory access
- Physical memory reuse
- Memory mapping during process scheduling
- Interprocess communication (IPC)
- Round-robin process scheduling
- Disk and file system management

## Project Components

| Class | Purpose |
|---|---|
| Hardware | Manages address translation, TLB, and cache hierarchy |
| Memory | Represents simulated physical memory |
| Cache | Implements cache storage, lookup, eviction, and writeback |
| CacheLine | Represents an individual cache line |
| Mapping | Maps virtual memory to physical memory |
| Allocation | Tracks memory allocated to a process |
| MemoryAccessViolation | Represents invalid memory access |
| ProcessTerminationException | Signals process termination |
| Kernel | Manages processes, scheduling, and memory allocation |
| PCB | Stores process information and memory mappings |
| UserProcess | Supports process execution and virtual memory access |
| Process | Provides the foundation for individual processes |
| Message | Represents messages exchanged between processes |
| MessageQueue | Manages incoming and outgoing messages |
| MessageExchange | Routes messages between processes |
| Disk | Implements simulated block-based disk storage |
| FileSystem | Manages file and directory operations |
| FileSystemEntry | Provides a common representation for files and directories |
| File | Represents individual files |
| Directory | Represents directories |
| Init | Initializes user processes |
| Idle | Runs when no other user process is runnable |
| Console | Handles console output |
| HelloWorld | Demonstrates process execution |
| GoodbyeWorld | Demonstrates process execution |
| Main | Initializes and starts the microkernel |

## Testing

| Test Class | Purpose |
|---|---|
| MemoryTest | Validates memory allocation, reading, writing, and freeing |
| MemoryTest2 | Tests memory persistence across scheduling changes |
| MemoryReuseTest | Validates physical memory reuse |
| MemoryViolationTest | Tests memory protection and invalid access handling |
| CacheTest | Validates cache read and write operations |
| CacheWritebackTest | Tests cache writeback and eviction |
| DiskTest | Validates disk operations |
| FileSystemTest | Tests file system functionality |
| FileSystemTest2 | Tests additional file system operations |

## Technologies
- Java
- IntelliJ IDEA
- Operating Systems
- Virtual Memory
- Memory Management
- Computer Architecture
- Cache Management
- Multithreading
- Semaphores
- Process Scheduling
- Interprocess Communication
- Object-Oriented Programming
- Git and GitHub

## How to Run
1. Clone the repository.
2. Open the project in IntelliJ IDEA.
3. Configure a Java Development Kit (JDK).
4. Mark the src folder as the Sources Root if necessary.
5. Run Main.java.

The project includes dedicated test classes for evaluating memory management, cache functionality, memory protection, disk operations, and file system behavior.

## Academic Context
Course: ICSI-412 — Operating Systems  
University: University at Albany, SUNY  
Semester: Fall 2026
