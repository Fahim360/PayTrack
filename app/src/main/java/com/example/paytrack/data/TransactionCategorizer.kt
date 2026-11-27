package com.example.paytrack.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

val TRANSACTION_CATEGORIES: List<String> = listOf(
    "Groceries",
    "Utilities",
    "Rent",
    "Dining",
    "Transport",
    "Healthcare",
    "Shopping",
    "Bills & Subscriptions",
    "Education",
    "Entertainment",
    "Savings & Transfer",
    "Other"
)

data class CategorySuggestion(
    val primaryCategory: String,
    val alternativeCategories: List<String>,
    val confidence: Double,
    val reason: String
)

class TransactionCategorizer {
    private val responseSchema = Schema.obj(
        properties = mapOf(
            "primaryCategory" to Schema.enumeration(
                values = TRANSACTION_CATEGORIES,
                description = "The single best spending category for this merchant or description."
            ),
            "alternativeCategories" to Schema.array(
                items = Schema.enumeration(values = TRANSACTION_CATEGORIES),
                description = "Up to 2 secondary plausible category labels ranked after primaryCategory."
            ),
            "confidence" to Schema.double(
                description = "Confidence score between 0.0 and 1.0."
            ),
            "reason" to Schema.string(
                description = "Concise one-sentence explanation for the suggested label."
            )
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = this@TransactionCategorizer.responseSchema
                temperature = 0.1f
            }
        )
    }

    suspend fun suggestCategory(
        merchantDescription: String,
        amount: Double? = null,
        currencySymbol: String = "৳"
    ): Result<CategorySuggestion> {
        val cleaned = merchantDescription.trim()
        if (cleaned.length < 2) {
            return Result.failure(IllegalArgumentException("Enter a merchant description first."))
        }

        val amountContext = amount?.takeIf { it > 0.0 }?.let {
            " Amount: ${PayrollCalculator.formatCurrency(it, currencySymbol)}."
        }.orEmpty()

        val prompt = buildString {
            append("Classify this personal finance transaction into the best spending category. ")
            append("Recognize both global and local South Asian/Bangladesh merchants ")
            append("(e.g., Shwapno/Chaldal/Meena Bazar -> Groceries; DESCO/DPDC/Titas/WASA/Grameenphone -> Utilities; ")
            append("House Rent/Flat Bhara -> Rent; Pathao/Uber/CNG/Fuel -> Transport; Lazz Pharma/Square Hospital -> Healthcare). ")
            append("Merchant / Description: \"$cleaned\".$amountContext")
        }

        return try {
            val response = withTimeout(30_000L) {
                model.generateContent(prompt)
            }
            val rawJson = response.text?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("AI categorizer returned an empty response."))

            val obj = JSONObject(rawJson)
            val primary = obj.optString("primaryCategory", "Other")
                .takeIf { it in TRANSACTION_CATEGORIES } ?: "Other"
            val altArray = obj.optJSONArray("alternativeCategories")
            val alternatives = mutableListOf<String>()
            if (altArray != null) {
                for (i in 0 until altArray.length()) {
                    val label = altArray.optString(i, "")
                    if (label in TRANSACTION_CATEGORIES && label != primary && label !in alternatives) {
                        alternatives.add(label)
                    }
                }
            }
            val confidence = obj.optDouble("confidence", 0.85).coerceIn(0.0, 1.0)
            val reason = obj.optString("reason", "Matched based on merchant description.")
                .trim()
                .ifEmpty { "Matched based on merchant description." }

            Result.success(
                CategorySuggestion(
                    primaryCategory = primary,
                    alternativeCategories = alternatives.take(2),
                    confidence = confidence,
                    reason = reason
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI categorization timed out", e)
            Result.failure(Exception("Categorization timed out. Check your internet connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI categorization failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "TransactionCategorizer"
    }
}
