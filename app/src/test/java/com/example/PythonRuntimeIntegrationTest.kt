package com.example

import com.example.core.runtime.PyError
import com.example.core.runtime.PyEvaluator
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PythonRuntimeIntegrationTest {

    private fun tempWorkDir(): File = Files.createTempDirectory("pystudio_test_").toFile()

    @Test
    fun `executes acceptance criteria scripts end to end offline`(): Unit = runBlocking {
        val dir = tempWorkDir()
        try {
            val output = StringBuilder()
            val prompts = mutableListOf<String>()

            val script = """
                print("Hello, World!")

                name = input("Enter your name: ")
                print("Hello", name)

                import math
                print(math.sqrt(144))

                for i in range(5):
                    print(i)
            """.trimIndent()

            val evaluator = PyEvaluator(
                workingDir = dir,
                onStdout = { output.append(it) },
                onStderr = {},
                onInput = { prompt ->
                    prompts.add(prompt)
                    "Ada"
                }
            )
            evaluator.executeSource(script, "main.py")

            assertEquals(listOf("Enter your name: "), prompts)
            val lines = output.toString().trim().lines()
            assertEquals(
                listOf("Hello, World!", "Hello Ada", "12.0", "0", "1", "2", "3", "4"),
                lines
            )
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `imports local Python module and performs file IO`(): Unit = runBlocking {
        val dir = tempWorkDir()
        try {
            File(dir, "math_helper.py").writeText(
                """
                def cube(n):
                    return n ** 3
                """.trimIndent()
            )
            val output = StringBuilder()
            val script = """
                from math_helper import cube
                with open("out.txt", "w") as f:
                    f.write(f"cube={cube(4)}")
                with open("out.txt", "r") as f:
                    print(f.read())
            """.trimIndent()

            val evaluator = PyEvaluator(
                workingDir = dir,
                onStdout = { output.append(it) },
                onStderr = {},
                onInput = { "" }
            )
            evaluator.executeSource(script, "main.py")

            assertEquals("cube=64", output.toString().trim())
            assertTrue(File(dir, "out.txt").exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `reports runtime exceptions with accurate traceback and line numbers`(): Unit = runBlocking {
        val dir = tempWorkDir()
        try {
            val script = """
                def divide(a, b):
                    return a / b

                divide(10, 0)
            """.trimIndent()

            val evaluator = PyEvaluator(
                workingDir = dir,
                onStdout = {},
                onStderr = {},
                onInput = { "" }
            )
            var caught: PyError? = null
            try {
                evaluator.executeSource(script, "calc.py")
            } catch (e: PyError) {
                caught = e
            }

            assertTrue(caught != null)
            assertEquals("ZeroDivisionError", caught!!.errorType)
            val tb = caught.formatTraceback()
            assertTrue(tb.contains("calc.py"))
            assertTrue(tb.contains("line 2"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `interrupts infinite loops cleanly via coroutine cancellation`(): Unit = runBlocking {
        val dir = tempWorkDir()
        try {
            var cancelled = false

            val job = launch(Dispatchers.Default) {
                val evaluator = PyEvaluator(
                    workingDir = dir,
                    onStdout = {},
                    onStderr = {},
                    onInput = { "" }
                )
                try {
                    evaluator.executeSource("i = 0\nwhile True:\n    i += 1\n", "loop.py")
                } catch (_: CancellationException) {
                    cancelled = true
                }
            }

            delay(80)
            job.cancel()
            job.join()
            assertTrue("Infinite loop should be interrupted cleanly", cancelled)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `executes classes comprehensions json and statistics`(): Unit = runBlocking {
        val dir = tempWorkDir()
        try {
            val output = StringBuilder()
            val script = """
                import json, statistics

                class StatsBox:
                    def __init__(self, nums):
                        self.nums = [x * 2 for x in nums if x > 0]
                    def summary(self):
                        return {"mean": statistics.mean(self.nums), "count": len(self.nums)}

                box = StatsBox([-2, 5, 10, 15])
                print(json.dumps(box.summary()))
            """.trimIndent()

            val evaluator = PyEvaluator(
                workingDir = dir,
                onStdout = { output.append(it) },
                onStderr = {},
                onInput = { "" }
            )
            evaluator.executeSource(script, "oop.py")
            assertEquals("{\"mean\": 20.0, \"count\": 3}", output.toString().trim())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `executes recursion try except base64 hashlib and re stdlib`(): Unit = runBlocking {
        val dir = tempWorkDir()
        try {
            val output = StringBuilder()
            val script = """
                import base64, hashlib, re

                def fact(n):
                    if n <= 1:
                        return 1
                    return n * fact(n - 1)

                try:
                    x = 1 / 0
                except ZeroDivisionError:
                    status = "caught"

                encoded = base64.b64encode("PyStudio")
                decoded = base64.b64decode(encoded)
                digest = hashlib.sha256("abc").hexdigest()[:8]
                matches = re.findall(r"\d+", "CS11 and CS12")

                print(fact(5), status, decoded, digest, len(matches))
            """.trimIndent()

            val evaluator = PyEvaluator(
                workingDir = dir,
                onStdout = { output.append(it) },
                onStderr = {},
                onInput = { "" }
            )
            evaluator.executeSource(script, "stdlib.py")
            assertEquals("120 caught PyStudio ba7816bf 2", output.toString().trim())
        } finally {
            dir.deleteRecursively()
        }
    }
}
