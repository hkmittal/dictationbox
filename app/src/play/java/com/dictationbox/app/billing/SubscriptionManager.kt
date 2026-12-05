package com.dictationbox.app.billing

import android.app.Activity
import android.util.Log
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesError
import com.revenuecat.purchases.interfaces.ReceiveCustomerInfoCallback
import com.revenuecat.purchases.models.StoreTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Single source of truth for subscription / entitlement state.
 *
 * Pro entitlement identifier in RevenueCat dashboard: "pro"
 * Offering identifier in RevenueCat dashboard:       "default"
 */
object SubscriptionManager {

    private const val TAG = "SubscriptionManager"
    const val ENTITLEMENT_PRO = "pro"

    // ── Pro status ────────────────────────────────────────────────────────
    private val _isPro = MutableStateFlow(false)
    val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    // ── Customer info (raw RevenueCat object) ─────────────────────────────
    private val _customerInfo = MutableStateFlow<CustomerInfo?>(null)
    val customerInfo: StateFlow<CustomerInfo?> = _customerInfo.asStateFlow()

    // ─────────────────────────────────────────────────────────────────────
    // Refresh entitlement status (call on app start + after purchase)
    // ─────────────────────────────────────────────────────────────────────

    fun refresh() {
        if (!Purchases.isConfigured) return
        Purchases.sharedInstance.getCustomerInfo(object : ReceiveCustomerInfoCallback {
            override fun onReceived(customerInfo: CustomerInfo) {
                _customerInfo.value = customerInfo
                val proActive = customerInfo.entitlements[ENTITLEMENT_PRO]?.isActive == true
                _isPro.value = proActive
                Log.i(TAG, "Customer info refreshed — isPro=$proActive")
            }

            override fun onError(error: PurchasesError) {
                Log.e(TAG, "Failed to fetch customer info: ${error.message}")
            }
        })
    }

    // ─────────────────────────────────────────────────────────────────────
    // Purchase (suspend-friendly wrapper)
    // ─────────────────────────────────────────────────────────────────────

    suspend fun purchasePackage(
        activity: Activity,
        pkg: Package
    ): PurchaseResult = suspendCancellableCoroutine { cont ->
        Purchases.sharedInstance.purchase(
            purchaseParams = com.revenuecat.purchases.PurchaseParams.Builder(activity, pkg).build(),
            callback = object : com.revenuecat.purchases.interfaces.PurchaseCallback {
                override fun onCompleted(
                    storeTransaction: StoreTransaction,
                    customerInfo: CustomerInfo
                ) {
                    _customerInfo.value = customerInfo
                    val proActive = customerInfo.entitlements[ENTITLEMENT_PRO]?.isActive == true
                    _isPro.value = proActive
                    Log.i(TAG, "Purchase completed — isPro=$proActive")
                    cont.resume(PurchaseResult.Success(customerInfo))
                }

                override fun onError(error: PurchasesError, userCancelled: Boolean) {
                    Log.e(TAG, "Purchase error: ${error.message}, userCancelled=$userCancelled")
                    cont.resume(
                        if (userCancelled) PurchaseResult.Cancelled
                        else PurchaseResult.Error(error.message)
                    )
                }
            }
        )
    }

    // ─────────────────────────────────────────────────────────────────────
    // Restore purchases
    // ─────────────────────────────────────────────────────────────────────

    suspend fun restorePurchases(): PurchaseResult = suspendCancellableCoroutine { cont ->
        Purchases.sharedInstance.restorePurchases(object : ReceiveCustomerInfoCallback {
            override fun onReceived(customerInfo: CustomerInfo) {
                _customerInfo.value = customerInfo
                val proActive = customerInfo.entitlements[ENTITLEMENT_PRO]?.isActive == true
                _isPro.value = proActive
                Log.i(TAG, "Restore complete — isPro=$proActive")
                cont.resume(PurchaseResult.Success(customerInfo))
            }

            override fun onError(error: PurchasesError) {
                Log.e(TAG, "Restore error: ${error.message}")
                cont.resume(PurchaseResult.Error(error.message))
            }
        })
    }
}

// ── Result sealed class ───────────────────────────────────────────────────────
sealed class PurchaseResult {
    data class Success(val customerInfo: CustomerInfo) : PurchaseResult()
    object Cancelled : PurchaseResult()
    data class Error(val message: String) : PurchaseResult()
}
