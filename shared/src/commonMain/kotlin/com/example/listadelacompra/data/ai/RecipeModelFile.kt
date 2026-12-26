package com.example.listadelacompra.data.ai

/**
 * A language model file that can read recipes: its [id] and [name] to show, where it is
 * downloaded from, what it is called on the phone, its exact size, which tells a complete download
 * from a cut one, and the least memory a phone needs to run it ([minDeviceMemoryBytes], 0 for any).
 */
data class RecipeModelFile(
    val id: String,
    val name: String,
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
        val QWEN3_4B = RecipeModelFile(
            id = "qwen3-4b",
            name = "Qwen3 4B",
            url = "https://huggingface.co/unsloth/Qwen3-4B-Instruct-2507-GGUF/resolve/main/Qwen3-4B-Instruct-2507-Q4_K_M.gguf",
            fileName = "Qwen3-4B-Instruct-2507-Q4_K_M.gguf",
            sizeBytes = 2_497_281_120L,
            minDeviceMemoryBytes = 5_500_000_000L
        )

        /**
         * Qwen3.5 2B, quantised to 4 bits (Apache 2.0): about half the size of [QWEN3_4B], so
         * faster, and on trial to see how well it reads recipes. It should take about 2 GB while it
         * runs (an estimate), so it is offered to phones of 4 GB. Public, no account needed.
         */
        val QWEN35_2B = RecipeModelFile(
            id = "qwen3.5-2b",
            name = "Qwen3.5 2B",
            url = "https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/main/Qwen3.5-2B-Q4_K_M.gguf",
            fileName = "Qwen3.5-2B-Q4_K_M.gguf",
            sizeBytes = 1_280_835_840L,
            minDeviceMemoryBytes = 3_500_000_000L
        )

        /**
         * Qwen2.5 7B Instruct, quantised to 4 bits (Apache 2.0), in a single file: more accurate
         * and about half as fast. It takes about 5.5 GB while it runs, so it needs a phone of
         * 12 GB (8 GB phones would be left with too little for the system and other apps).
         */
        val QWEN25_7B = RecipeModelFile(
            id = "qwen2.5-7b",
            name = "Qwen2.5 7B",
            url = "https://huggingface.co/bartowski/Qwen2.5-7B-Instruct-GGUF/resolve/main/Qwen2.5-7B-Instruct-Q4_K_M.gguf",
            fileName = "Qwen2.5-7B-Instruct-Q4_K_M.gguf",
            sizeBytes = 4_683_074_240L,
            minDeviceMemoryBytes = 9_500_000_000L
        )

        /** The model selected when none is downloaded. */
        val DEFAULT = QWEN3_4B

        /** Every model that can be chosen, in the order they are offered. */
        val ALL = listOf(QWEN3_4B, QWEN35_2B, QWEN25_7B)
    }
}

/**
 * The folder the recipe models are kept in, given by each platform: one the system doesn't back
 * up, since each file is gigabytes big and can be downloaded again. It holds only known models.
 */
data class ModelDirectory(val path: String)

/** The phone's total memory, given by each platform, to tell whether it can run each recipe model. */
data class DeviceMemory(val totalBytes: Long)
