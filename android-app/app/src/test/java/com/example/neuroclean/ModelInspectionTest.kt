package com.example.neuroclean

import org.junit.Test
import org.tensorflow.lite.Interpreter
import java.io.File

class ModelInspectionTest {

    @Test
    fun inspectAllModels() {
        val assetsDir = File("src/main/assets")
        println("Assets Directory absolute path: ${assetsDir.absolutePath}")
        val tfliteFiles = assetsDir.listFiles { _, name -> name.endsWith(".tflite") } ?: emptyArray()

        println("\nFound ${tfliteFiles.size} TFLite model files in assets:")

        for (file in tfliteFiles.sortedBy { it.name }) {
            println("\n==================================================")
            println("=== Model File: ${file.name} (${String.format("%.2f", file.length() / (1024 * 1024.0))} MB)")
            println("==================================================")
            try {
                val interpreter = Interpreter(file)
                val inputCount = interpreter.inputTensorCount
                val outputCount = interpreter.outputTensorCount

                println("Input Tensors ($inputCount):")
                for (i in 0 until inputCount) {
                    val tensor = interpreter.getInputTensor(i)
                    println("  Input [$i]: name='${tensor.name()}', shape=${tensor.shape().contentToString()}, dataType=${tensor.dataType()}")
                }

                println("Output Tensors ($outputCount):")
                for (i in 0 until outputCount) {
                    val tensor = interpreter.getOutputTensor(i)
                    println("  Output [$i]: name='${tensor.name()}', shape=${tensor.shape().contentToString()}, dataType=${tensor.dataType()}")
                }

                interpreter.close()
            } catch (e: Exception) {
                println("Failed to inspect ${file.name}: ${e.message}")
            }
        }
    }
}
