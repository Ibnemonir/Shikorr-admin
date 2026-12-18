package com.example.admin.data

import com.example.admin.webview.AdminWebConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

sealed interface ApiCallResult<out T> {
    data class Success<T>(val data: T) : ApiCallResult<T>
    data class Error(val message: String) : ApiCallResult<Nothing>
}

class SmartAdminApiClient {

    suspend fun ping(baseUrl: String, bearerToken: String): ApiCallResult<Unit> =
        withContext(Dispatchers.IO) {
            executeRequest(
                endpointUrl = "${baseUrl.trimEnd('/')}/ping",
                method = "GET",
                bearerToken = bearerToken,
                bodyJson = null,
            ) {
                Unit
            }
        }

    suspend fun fetchOrders(baseUrl: String, bearerToken: String): ApiCallResult<List<AdminOrder>> =
        withContext(Dispatchers.IO) {
            executeRequest(
                endpointUrl = "${baseUrl.trimEnd('/')}/orders",
                method = "GET",
                bearerToken = bearerToken,
                bodyJson = null,
            ) { raw ->
                val array = extractJsonArray(raw, "orders", "data")
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val id = obj.optString("id").ifBlank { obj.optString("order_number", "SHK-${i + 1}") }
                        add(
                            AdminOrder(
                                id = id,
                                customer = obj.optString("customer", obj.optString("customer_name", "Customer")),
                                phone = obj.optString("phone", obj.optString("customer_phone", "")),
                                payment = obj.optString("payment", obj.optString("payment_method", "COD")),
                                total = obj.optInt("total", obj.optInt("grand_total", 0)),
                                status = OrderStatus.fromApi(obj.optString("status")),
                            ),
                        )
                    }
                }
            }
        }

    suspend fun updateOrderStatus(
        baseUrl: String,
        bearerToken: String,
        orderId: String,
        status: OrderStatus,
    ): ApiCallResult<Unit> = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("status", status.apiValue).toString()
        executeRequest(
            endpointUrl = "${baseUrl.trimEnd('/')}/orders/$orderId/status",
            method = "PATCH",
            bearerToken = bearerToken,
            bodyJson = payload,
        ) {
            Unit
        }
    }

    suspend fun fetchProducts(baseUrl: String, bearerToken: String): ApiCallResult<List<AdminProduct>> =
        withContext(Dispatchers.IO) {
            executeRequest(
                endpointUrl = "${baseUrl.trimEnd('/')}/products",
                method = "GET",
                bearerToken = bearerToken,
                bodyJson = null,
            ) { raw ->
                val array = extractJsonArray(raw, "products", "data")
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        add(
                            AdminProduct(
                                id = obj.optLong("id", (i + 1).toLong()),
                                name = obj.optString("name", "Product"),
                                category = obj.optString("category", obj.optString("cat", "Shikorr Craft")),
                                price = obj.optInt("price", 0),
                                stock = obj.optInt("stock", 0),
                                isFlash = obj.optBoolean("flash", obj.optBoolean("is_flash", false)),
                            ),
                        )
                    }
                }
            }
        }

    suspend fun toggleFlash(
        baseUrl: String,
        bearerToken: String,
        productId: Long,
        enabled: Boolean,
    ): ApiCallResult<Unit> = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("flash", enabled).toString()
        executeRequest(
            endpointUrl = "${baseUrl.trimEnd('/')}/products/$productId/flash",
            method = "PATCH",
            bearerToken = bearerToken,
            bodyJson = payload,
        ) {
            Unit
        }
    }

    private fun extractJsonArray(raw: String, primaryKey: String, secondaryKey: String): JSONArray {
        val trimmed = raw.trim()
        if (trimmed.startsWith("[")) {
            return JSONArray(trimmed)
        }
        val obj = JSONObject(trimmed)
        return obj.optJSONArray(primaryKey) ?: obj.optJSONArray(secondaryKey) ?: JSONArray()
    }

    private fun <T> executeRequest(
        endpointUrl: String,
        method: String,
        bearerToken: String,
        bodyJson: String?,
        parser: (String) -> T,
    ): ApiCallResult<T> {
        val safeUrl = AdminWebConfig.normalizeTrustedAdminUrl(endpointUrl)
            ?: return ApiCallResult.Error("Invalid shikorr.com HTTPS URL")
        if (bearerToken.isBlank()) {
            return ApiCallResult.Error("Missing Bearer token")
        }

        var connection: HttpURLConnection? = null
        return try {
            val url = URL(safeUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Authorization", "Bearer $bearerToken")
                setRequestProperty("Accept", "application/json")
                if (bodyJson != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
            }

            if (bodyJson != null) {
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(bodyJson)
                    writer.flush()
                }
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use(BufferedReader::readText).orEmpty()

            if (code in 200..299) {
                ApiCallResult.Success(parser(body))
            } else {
                ApiCallResult.Error("HTTP $code")
            }
        } catch (e: Exception) {
            ApiCallResult.Error(e.message ?: "Network error")
        } finally {
            connection?.disconnect()
        }
    }
}
