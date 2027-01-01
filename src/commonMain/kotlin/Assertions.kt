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

import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlin.powerassert.ExperimentalPowerAssert
import kotlin.powerassert.PowerAssert
import kotlin.reflect.typeOf
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.asserter

@OptIn(ExperimentalContracts::class, ExperimentalPowerAssert::class)
public fun assert(
    actual: Boolean,
    @PowerAssert.Ignore message: String? = null
) {
    contract {
        returns() implies actual
    }
    return asserter.assertTrue(message ?: "Expected value to be true.", actual)
}

/**
 * Asserts that the [actual] value is `true`, building the failure message only if it is not.
 *
 * The power-assert compiler plugin redirects the calls of `assert(actual)` and
 * `assert(actual, message)` here, passing the diagram as the [lazyMessage], so that
 * a passing assertion never calls `toString()` on the values of the asserted expression.
 * The plugin chooses the overload with the most parameters, and it requires all the
 * parameters of the called function followed by the message, therefore [message] has
 * to stay here, together with its default value.
 * It is annotated with [PowerAssert.Ignore] in both overloads, because otherwise
 * the diagram would also break down the expression passed as the [message].
 *
 * @param actual the asserted value.
 * @param message the text to put directly before the [lazyMessage], if any.
 * @param lazyMessage the function building the failure message.
 * @throws AssertionError if [actual] is `false`.
 */
@OptIn(ExperimentalContracts::class, ExperimentalPowerAssert::class)
public fun assert(
    actual: Boolean,
    @PowerAssert.Ignore message: String? = null,
    lazyMessage: () -> String
) {
    contract {
        returns() implies actual
    }
    asserter.assertTrue({ message.orEmpty() + lazyMessage() }, actual)
}

/**
 * Asserts that this object is not `null` and runs the [block] of assertions on it.
 *
 * Returns the asserted object, so that it can be used further, e.g.:
 *
 * ```kotlin
 * val session = createSession() should {
 *     have(id.isNotBlank())
 * }
 * ```
 *
 * Note: the returned value has the type of the receiver, therefore a type
 * narrowing done with [be] inside the [block] will not be reflected in the
 * type of the returned value.
 *
 * @param block the assertions to run on this object.
 * @return this object, guaranteed to be non-`null`.
 * @throws AssertionError if this object is `null`, or if any assertion in the [block] fails.
 */
@OptIn(ExperimentalContracts::class)
public infix fun <T> T?.should(block: T.() -> Unit): T & Any {
    contract {
        callsInPlace(block, InvocationKind.EXACTLY_ONCE)
        returns() implies (this@should != null)
    }
    assertNotNull(this)
    block()
    return this
}

@OptIn(ExperimentalContracts::class)
public inline fun <reified T> Any?.be() {
    contract {
        returns() implies (this@be is T)
    }
    if (this !is T) {
        asserter.fail("$this\n|- should be of type <${typeOf<T>()}>, actual <${this!!::class}>")
    }
}

@OptIn(ExperimentalPowerAssert::class)
public fun have(
    condition: Boolean,
    @PowerAssert.Ignore message: String? = null
) {
    assertTrue(condition, message)
}

/**
 * Asserts that the [condition] is `true`, building the failure message only if it is not.
 *
 * It is the counterpart of the [assert] with a `lazyMessage`, and the power-assert compiler
 * plugin uses it in the same way.
 *
 * @param condition the asserted condition.
 * @param message the text to put directly before the [lazyMessage], if any.
 * @param lazyMessage the function building the failure message.
 * @throws AssertionError if [condition] is `false`.
 */
@OptIn(ExperimentalPowerAssert::class)
public fun have(
    condition: Boolean,
    @PowerAssert.Ignore message: String? = null,
    lazyMessage: () -> String
) {
    asserter.assertTrue({ message.orEmpty() + lazyMessage() }, condition)
}

public infix fun <T, R : Comparable<R>> Iterable<T>.beOrderedBy(selector: (T) -> R) {
    val values = map(selector)
    val sortedValues = values.sorted()
    if (values != sortedValues) {
        asserter.fail(
            "Iterable is not ordered by the given selector. Expected: $sortedValues, Actual: $values"
        )
    }
}
