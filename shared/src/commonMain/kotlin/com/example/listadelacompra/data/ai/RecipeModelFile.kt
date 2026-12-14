package com.example.listadelacompra.data.ai

/**
 * The language model file that reads recipes: where it is downloaded from, what it is called on
 * the phone, its exact size, which tells a complete download from a cut one, and the least memory
 * a phone needs to run it ([minDeviceMemoryBytes], 0 for any).
 */
data class RecipeModelFile(
    val url: String,
    val fileName: String,
    val sizeBytes: Long,
    val minDeviceMemoryBytes: Long = 0
) {
    companion object {
        /**
         * Qwen3 4B Instruct 2507, quantised to 4 bits (Apache 2.0): it understands Spanish and
         * English, follows a JSON schema and answers without a thinking block. It takes about
         * 3.5 GB of memory while it runs, so it needs a phone of 6 GB (which reports a bit less
         * than that as its total). Public, no account needed.
         */
        val DEFAULT = RecipeModelFile(
            url = "https://huggingface.co/unsloth/Qwen3-4B-Instruct-2507-GGUF/resolve/main/Qwen3-4B-Instruct-2507-Q4_K_M.gguf",
            fileName = "Qwen3-4B-Instruct-2507-Q4_K_M.gguf",
            sizeBytes = 2_497_281_120L,
            minDeviceMemoryBytes = 5_500_000_000L
        )
    }
}

/**
 * The folder the recipe model is kept in, given by each platform: one the system doesn't back up,
 * since the file is gigabytes big and can be downloaded again. It holds only the current model.
 */
data class ModelDirectory(val path: String)

/** The phone's total memory, given by each platform, to tell whether it can run the recipe model. */
data class DeviceMemory(val totalBytes: Long)
