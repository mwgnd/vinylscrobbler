package dev.lsy.vinylscrobbler.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import dev.lsy.vinylscrobbler.data.entitlement.Entitlement
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object SupporterProducts {
    data class Tier(val sku: String, val fallback: String)

    val TIERS: List<Tier> = listOf(
        Tier("supporter_1", "1"),
        Tier("supporter_3", "3"),
        Tier("supporter_5", "5"),
    )
    val SKUS: List<String> = TIERS.map { it.sku }
}

class BillingRepository(
    context: Context,
    private val entitlement: Entitlement,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _error = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val error: SharedFlow<String> = _error.asSharedFlow()

    private var products: List<ProductDetails> = emptyList()

    private val purchasesListener = PurchasesUpdatedListener { result, purchases ->
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases.orEmpty().forEach { handle(it) }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> scope.launch { _error.emit(result.debugMessage.orEmpty()) }
        }
    }

    private val client = BillingClient.newBuilder(context)
        .setListener(purchasesListener)
        // Supporter tiers are one-time INAPP products; no subscriptions to declare.
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build(),
        )
        .enableAutoServiceReconnection()
        .build()

    fun start() {
        if (client.connectionState == BillingClient.ConnectionState.CONNECTED) return
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch {
                        loadProducts()
                        restore()
                    }
                } else {
                    _ready.value = false
                }
            }

            override fun onBillingServiceDisconnected() {
                _ready.value = false
            }
        })
    }

    fun formattedPrice(sku: String): String? =
        products.firstOrNull { it.productId == sku }
            ?.oneTimePurchaseOfferDetails
            ?.formattedPrice

    fun purchase(activity: Activity, sku: String) {
        val details = products.firstOrNull { it.productId == sku }
        if (details == null) {
            scope.launch { _error.emit("PRODUCT_NOT_READY") }
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build(),
                ),
            )
            .build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            scope.launch { _error.emit(result.debugMessage.orEmpty()) }
        }
    }

    suspend fun restore() {
        if (client.connectionState != BillingClient.ConnectionState.CONNECTED) return
        val purchases = suspendCancellableCoroutine { cont ->
            client.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder()
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build(),
            ) { result, list ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) cont.resume(list) else cont.resume(emptyList())
            }
        }
        purchases.forEach { handle(it) }
    }

    private suspend fun loadProducts() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                SupporterProducts.SKUS.map { sku ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(sku)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                },
            )
            .build()
        val result = client.queryProductDetails(params)
        products = result.productDetailsList.orEmpty()
        _ready.value = true
    }

    private fun handle(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        if (!purchase.isAcknowledged) {
            scope.launch {
                client.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build(),
                )
            }
        }
        val sku = purchase.products.firstOrNull().orEmpty()
        scope.launch { entitlement.markOwned(sku) }
    }
}
