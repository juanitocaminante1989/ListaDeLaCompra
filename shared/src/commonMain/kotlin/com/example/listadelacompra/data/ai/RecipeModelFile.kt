package com.example.listadelacompra.data.ai

/**
 * The language model file that reads recipes: where it is downloaded from, what it is called on
 * the phone and its exact size, which tells a complete download from a cut one.
 */
data class RecipeModelFile(val url: String, val fileName: String, val sizeBytes: Long) {
    companion object {
        /**
         * Qwen2.5 1.5B Instruct, quantised to 4 bits (Apache 2.0): small enough for a phone, it
         * understands Spanish and English and follows a JSON schema. Public, no account needed.
         */
        val DEFAULT = RecipeModelFile(
            url = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
            fileName = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
            sizeBytes = 1_117_320_736L
        )
    }
}

/**
 * The folder the recipe model is kept in, given by each platform: one the system doesn't back up,
 * since the file is over a gigabyte and can be downloaded again.
 */
data class ModelDirectory(val path: String)
