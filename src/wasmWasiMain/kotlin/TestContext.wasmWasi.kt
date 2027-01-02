/*
 * Copyright 2024-2025 Kazimierz Pogoda / Xemantic
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.xemantic.kotlin.test

import kotlin.wasm.WasmImport
import kotlin.wasm.unsafe.Pointer
import kotlin.wasm.unsafe.UnsafeWasmMemoryApi
import kotlin.wasm.unsafe.withScopedMemoryAllocator

/**
 * Reads the environment variable through the WASI preview 1 `environ_get` call.
 *
 * Note: a WASI module sees only the variables handed over by its runtime,
 * e.g. Wasmtime passes none, unless started with `--env NAME=value` or `-S inherit-env`.
 */
@OptIn(UnsafeWasmMemoryApi::class, ExperimentalWasmInterop::class)
public actual fun getEnv(
    name: String
): String? = withScopedMemoryAllocator { allocator ->
    val sizes = allocator.allocate(8)
    if (environSizesGet(sizes.address.toInt(), (sizes + 4).address.toInt()) != 0) return null
    val count = sizes.loadInt()
    val bufferSize = (sizes + 4).loadInt()
    if (count == 0) return null
    val entries = allocator.allocate(count * 4)
    val buffer = allocator.allocate(bufferSize)
    if (environGet(entries.address.toInt(), buffer.address.toInt()) != 0) return null
    val prefix = "$name=".encodeToByteArray()
    for (index in 0 until count) {
        // each entry is a pointer to a null-terminated `NAME=value` UTF-8 string
        val entry = Pointer((entries + index * 4).loadInt().toUInt())
        if (prefix.indices.all { (entry + it).loadByte() == prefix[it] }) {
            var length = 0
            while ((entry + prefix.size + length).loadByte() != 0.toByte()) length++
            return ByteArray(length) {
                (entry + prefix.size + it).loadByte()
            }.decodeToString()
        }
    }
    null
}

public actual val isBrowserPlatform: Boolean = false

@OptIn(ExperimentalWasmInterop::class)
@WasmImport("wasi_snapshot_preview1", "environ_sizes_get")
private external fun environSizesGet(countPointer: Int, bufferSizePointer: Int): Int

@OptIn(ExperimentalWasmInterop::class)
@WasmImport("wasi_snapshot_preview1", "environ_get")
private external fun environGet(entriesPointer: Int, bufferPointer: Int): Int
