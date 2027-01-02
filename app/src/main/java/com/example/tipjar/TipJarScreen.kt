package com.example.tipjar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.billingclient.api.ProductDetails
import com.example.R
import com.example.ui.theme.AdaptiveCyan
import com.example.ui.theme.AdaptivePositive
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.HighDensityBorder
import com.example.ui.theme.HighDensityCard
import com.example.ui.theme.HighDensityCardElevated
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.TelemetryMonoFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.bounceClickScale
import com.example.ui.theme.tvFocusHighlight

data class TipJarConfig(
    val appName: String
)

private data class TipTierUi(
    val productId: String,
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val accent: Color
)

/**
 * Multi-device, RTL-safe, fully localized Tip Jar screen using Google Play Billing prices.
 * Switches between a vertical list on phones (< 600.dp) and a 3-column row on tablets/TVs.
 */
@Composable
fun TipJarScreen(
    config: TipJarConfig,
    products: List<ProductDetails>,
    isBillingAvailable: Boolean,
    onSelectTip: (ProductDetails) -> Unit,
    onDismiss: (() -> Unit)? = null,
    onDontAskAgain: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val tiers = listOf(
        TipTierUi(
            productId = TipJarBillingHelper.PRODUCT_TIP_SMALL,
            title = stringResource(R.string.tip_jar_tier_small_title),
            desc = stringResource(R.string.tip_jar_tier_small_desc),
            icon = Icons.Default.LocalCafe,
            accent = AdaptiveCyan
        ),
        TipTierUi(
            productId = TipJarBillingHelper.PRODUCT_TIP_MEDIUM,
            title = stringResource(R.string.tip_jar_tier_medium_title),
            desc = stringResource(R.string.tip_jar_tier_medium_desc),
            icon = Icons.Default.LunchDining,
            accent = AdaptivePositive
        ),
        TipTierUi(
            productId = TipJarBillingHelper.PRODUCT_TIP_LARGE,
            title = stringResource(R.string.tip_jar_tier_large_title),
            desc = stringResource(R.string.tip_jar_tier_large_desc),
            icon = Icons.Default.RocketLaunch,
            accent = WarningAmber
        )
    )
    val byId = products.associateBy { it.productId }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(AdaptivePositive.copy(alpha = 0.2f), AdaptiveCyan.copy(alpha = 0.16f))
                        )
                    )
                    .border(1.dp, AdaptivePositive.copy(alpha = 0.55f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = AdaptivePositive,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = stringResource(R.string.tip_jar_header, config.appName),
                fontFamily = DisplayFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = stringResource(R.string.tip_jar_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            lineHeight = 19.sp
        )

        if (!isBillingAvailable || products.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f))
                    .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.tip_jar_error_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 600.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    tiers.forEach { tier ->
                        val product = byId[tier.productId]
                        TipTierCard(
                            tier = tier,
                            formattedPrice = product?.oneTimePurchaseOfferDetails?.formattedPrice,
                            enabled = product != null,
                            onClick = { if (product != null) onSelectTip(product) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    tiers.forEach { tier ->
                        val product = byId[tier.productId]
                        TipTierCard(
                            tier = tier,
                            formattedPrice = product?.oneTimePurchaseOfferDetails?.formattedPrice,
                            enabled = product != null,
                            onClick = { if (product != null) onSelectTip(product) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (onDismiss != null || onDontAskAgain != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                if (onDontAskAgain != null) {
                    TextButton(
                        onClick = onDontAskAgain,
                        modifier = Modifier
                            .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                            .focusable()
                    ) {
                        Text(
                            text = stringResource(R.string.tip_jar_btn_dont_ask),
                            color = TextSecondary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 12.sp
                        )
                    }
                }
                if (onDismiss != null) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .tvFocusHighlight(shape = RoundedCornerShape(8.dp))
                            .focusable()
                    ) {
                        Text(
                            text = stringResource(R.string.tip_jar_btn_not_now),
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TipTierCard(
    tier: TipTierUi,
    formattedPrice: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = HighDensityCard),
        border = BorderStroke(1.dp, tier.accent.copy(alpha = if (enabled) 0.45f else 0.22f)),
        modifier = modifier
            .bounceClickScale(0.985f)
            .tvFocusHighlight(shape = RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(tier.accent.copy(alpha = 0.08f), HighDensityCardElevated.copy(alpha = 0.55f))
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tier.accent.copy(alpha = 0.14f))
                        .border(1.dp, tier.accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = tier.icon,
                        contentDescription = null,
                        tint = tier.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tier.title,
                        fontFamily = DisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = tier.desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (tier.accent == AdaptivePositive) NeonGreen else tier.accent,
                    contentColor = Color(0xFF06131A),
                    disabledContainerColor = HighDensityCardElevated,
                    disabledContentColor = TextSecondary
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = if (!formattedPrice.isNullOrBlank()) formattedPrice
                    else stringResource(R.string.tip_jar_btn_tip),
                    fontFamily = if (!formattedPrice.isNullOrBlank()) TelemetryMonoFontFamily else DisplayFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
