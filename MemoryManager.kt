package com.blurr.voice.data

import android.content.Context
import android.util.Log
import com.blurr.voice.api.EmbeddingService
import com.blurr.voice.MyApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * Manager class for handling memory operations with embeddings
 */
class MemoryManager(private val context: Context) {
    
    private val database = AppDatabase.getDatabase(context)
    private val memoryDao = database.memoryDao()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    /**
     * Add a new memory with embedding, checking for duplicates first
     */
    suspend fun addMemory(originalText: String, checkDuplicates: Boolean = true): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val cleanText = originalText.trim().take(MAX_MEMORY_LENGTH)
                if (cleanText.isBlank()) return@withContext false

                if (checkDuplicates && findSimilarMemories(cleanText, similarityThreshold = 0.85f).isNotEmpty()) {
                    return@withContext true
                }

                // Embeddings improve semantic search, but are optional. Memories must
                // remain usable when the user has no API key or is offline.
                val embedding = runCatching {
                    EmbeddingService.generateEmbedding(cleanText, "RETRIEVAL_DOCUMENT", maxRetries = 1)
                }.getOrNull()
                val embeddingJson = embedding?.let { JSONArray(it).toString() } ?: ""
                
                // Create memory entity
                val memory = Memory(
                    originalText = cleanText,
                    embedding = embeddingJson
                )
                
                // Save to database
                val id = memoryDao.insertMemory(memory)
                Log.d("MemoryManager", "Successfully added memory with ID: $id")
                return@withContext true
                
            } catch (e: Exception) {
                Log.e("MemoryManager", "Error adding memory $e", e)
                return@withContext false
            }
        }
    }

    /**
     * Fire-and-forget version of addMemory that is not tied to an Activity scope.
     * Uses an internal SupervisorJob so it won't be cancelled when a caller finishes.
     */
    fun addMemoryFireAndForget(originalText: String, checkDuplicates: Boolean = true) {
        ioScope.launch {
            try {
                val result = addMemory(originalText, checkDuplicates)
                Log.d("MemoryManager", "Fire-and-forget addMemory result=$result")
            } catch (e: Exception) {
                Log.e("MemoryManager", "Fire-and-forget addMemory error", e)
            }
        }
    }
    
    /**
     * Search for relevant memories based on a query
     */
    suspend fun searchMemories(query: String, topK: Int = 3): List<String> {
        return withContext(Dispatchers.IO) {
            try {
                val cleanQuery = query.trim()
                if (cleanQuery.isBlank() || topK <= 0) return@withContext emptyList()
                val allMemories = memoryDao.getAllMemoriesList()
                if (allMemories.isEmpty()) return@withContext emptyList()

                val queryEmbedding = runCatching {
                    EmbeddingService.generateEmbedding(cleanQuery, "RETRIEVAL_QUERY", maxRetries = 1)
                }.getOrNull()
                val queryTokens = tokenize(cleanQuery)

                allMemories.mapNotNull { memory ->
                    val storedEmbedding = if (memory.embedding.isBlank()) emptyList() else parseEmbeddingFromJson(memory.embedding)
                    val semanticScore = if (queryEmbedding != null && storedEmbedding.isNotEmpty()) {
                        calculateCosineSimilarity(queryEmbedding, storedEmbedding).coerceAtLeast(0f)
                    } else 0f
                    val lexicalScore = lexicalSimilarity(queryTokens, tokenize(memory.originalText))
                    val score = if (semanticScore > 0f) maxOf(semanticScore, lexicalScore * 0.85f) else lexicalScore
                    if (score > 0f) memory.originalText to score else null
                }.sortedByDescending { it.second }.take(topK).map { it.first }
            } catch (e: Exception) {
                Log.e("MemoryManager", "Error searching memories", e)
                emptyList()
            }
        }
    }

    /**
     * Get relevant memories for a task and format them for prompt augmentation
     */
    suspend fun getRelevantMemories(taskDescription: String): String {
        val relevantMemories = searchMemories(taskDescription, topK = 3)
        
        return if (relevantMemories.isNotEmpty()) {
            buildString {
                appendLine("--- Relevant Information ---")
                relevantMemories.forEach { memory ->
                    appendLine("- $memory")
                }
                appendLine()
                appendLine("--- My Task ---")
                appendLine(taskDescription)
            }
        } else {
            // If no relevant memories, just return the original task
            taskDescription
        }
    }
    
    /**
     * Get memory count
     */
    suspend fun getMemoryCount(): Int {
        return withContext(Dispatchers.IO) {
            memoryDao.getMemoryCount()
        }
    }
    
    /**
     * Get all memories as a list
     */
    suspend fun getAllMemoriesList(): List<Memory> {
        return withContext(Dispatchers.IO) {
            memoryDao.getAllMemoriesList()
        }
    }
    
    /**
     * Delete all memories
     */
    suspend fun clearAllMemories() {
        withContext(Dispatchers.IO) {
            memoryDao.deleteAllMemories()
            Log.d("MemoryManager", "All memories cleared")
        }
    }
    
    /**
     * Delete a specific memory by ID
     */
    suspend fun deleteMemoryById(id: Long): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                memoryDao.deleteMemoryById(id)
                Log.d("MemoryManager", "Successfully deleted memory with ID: $id")
                true
            } catch (e: Exception) {
                Log.e("MemoryManager", "Error deleting memory with ID: $id", e)
                false
            }
        }
    }
    
    /**
     * Find memories similar to the given text
     */
    suspend fun findSimilarMemories(text: String, similarityThreshold: Float = 0.8f): List<String> {
        return withContext(Dispatchers.IO) {
            try {
                val queryTokens = tokenize(text)
                if (queryTokens.isEmpty()) return@withContext emptyList()
                val allMemories = memoryDao.getAllMemoriesList()
                if (allMemories.isEmpty()) return@withContext emptyList()
                val queryEmbedding = runCatching {
                    EmbeddingService.generateEmbedding(text, "RETRIEVAL_QUERY", maxRetries = 1)
                }.getOrNull()

                allMemories.mapNotNull { memory ->
                    val storedEmbedding = if (memory.embedding.isBlank()) emptyList() else parseEmbeddingFromJson(memory.embedding)
                    val semantic = if (queryEmbedding != null && storedEmbedding.isNotEmpty()) {
                        calculateCosineSimilarity(queryEmbedding, storedEmbedding)
                    } else 0f
                    val lexical = lexicalSimilarity(queryTokens, tokenize(memory.originalText))
                    if (maxOf(semantic, lexical) >= similarityThreshold) memory.originalText else null
                }
            } catch (e: Exception) {
                Log.e("MemoryManager", "Error finding similar memories", e)
                emptyList()
            }
        }
    }

    /** Update an existing memory without requiring a network connection. */
    suspend fun updateMemory(id: Long, newText: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val cleanText = newText.trim().take(MAX_MEMORY_LENGTH)
            if (cleanText.isBlank()) return@withContext false
            val existing = memoryDao.getMemoryById(id) ?: return@withContext false
            val embedding = runCatching {
                EmbeddingService.generateEmbedding(cleanText, "RETRIEVAL_DOCUMENT", maxRetries = 1)
            }.getOrNull()
            memoryDao.updateMemory(existing.copy(
                originalText = cleanText,
                embedding = embedding?.let { JSONArray(it).toString() } ?: "",
                timestamp = System.currentTimeMillis()
            ))
            true
        } catch (e: Exception) {
            Log.e("MemoryManager", "Error updating memory", e)
            false
        }
    }

    private fun tokenize(value: String): Set<String> =
        value.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 1 }.toSet()

    private fun lexicalSimilarity(query: Set<String>, candidate: Set<String>): Float {
        if (query.isEmpty() || candidate.isEmpty()) return 0f
        val intersection = query.intersect(candidate).size.toFloat()
        return intersection / query.size.toFloat()
    }

    /**
     * Parse embedding from JSON string
     */
    private fun parseEmbeddingFromJson(embeddingJson: String): List<Float> {
        return try {
            val jsonArray = JSONArray(embeddingJson)
            (0 until jsonArray.length()).map { i ->
                jsonArray.getDouble(i).toFloat()
            }
        } catch (e: Exception) {
            Log.e("MemoryManager", "Error parsing embedding JSON", e)
            emptyList()
        }
    }
    
    /**
     * Calculate cosine similarity between two vectors
     */
    private fun calculateCosineSimilarity(vector1: List<Float>, vector2: List<Float>): Float {
        if (vector1.size != vector2.size) {
            Log.w("MemoryManager", "Vector dimensions don't match: ${vector1.size} vs ${vector2.size}")
            return 0f
        }
        
        var dotProduct = 0f
        var norm1 = 0f
        var norm2 = 0f
        
        for (i in vector1.indices) {
            dotProduct += vector1[i] * vector2[i]
            norm1 += vector1[i] * vector1[i]
            norm2 += vector2[i] * vector2[i]
        }
        
        val denominator = kotlin.math.sqrt(norm1) * kotlin.math.sqrt(norm2)
        return if (denominator > 0) dotProduct / denominator else 0f
    }
    
    companion object {
        private const val MAX_MEMORY_LENGTH = 4000
        private var instance: MemoryManager? = null
        
        fun getInstance(context: Context = MyApplication.appContext): MemoryManager {
            return instance ?: synchronized(this) {
                instance ?: MemoryManager(context).also { instance = it }
            }
        }
    }
} 