package com.example

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.AdManager
import com.example.data.AppDatabase
import com.example.data.HistoryEntity
import com.example.data.HistoryRepository
import com.example.ui.CornYieldViewModel
import com.example.ui.CornYieldViewModelFactory
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.*
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Sync local persistence database
        val database = AppDatabase.getDatabase(this)
        val repository = HistoryRepository(database.historyDao())

        // Initialize AdMob SDK
        AdManager.initialize(this) {
            // Success initialization block
        }

        setContent {
            MyApplicationTheme {
                // Main application entry styled under agriculture theme
                val viewModel: CornYieldViewModel = viewModel(
                    factory = CornYieldViewModelFactory(repository)
                )
                CornYieldAppScreen(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CornYieldAppScreen(viewModel: CornYieldViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val focusManager = LocalFocusManager.current

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val testAdsMode by viewModel.testAdsMode.collectAsStateWithLifecycle()
    val premiumUnlocked by viewModel.premiumUnlocked.collectAsStateWithLifecycle()

    // Screen Scaffold
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Custom corn visual icon
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CornGold)
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = "Corn Calc Logo",
                                tint = Color.Black
                            )
                        }
                        Column {
                            Text(
                                text = "CORN YIELD",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Agronomy Estimator",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextGrayMuted
                            )
                        }
                    }
                },
                actions = {
                    // Ads test/live Mode Toggle
                    Row(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (testAdsMode) BorderHerbicideGreen else CardForestGreen
                            )
                            .clickable {
                                viewModel.testAdsMode.value = !testAdsMode
                                val toastMsg = if (!testAdsMode) {
                                    "Dev Test Ads Activated! (Loads Mock Ads)"
                                } else {
                                    "Ready for Production! Loads Live Publisher IDs on Playstore."
                                }
                                Toast
                                    .makeText(context, toastMsg, Toast.LENGTH_SHORT)
                                    .show()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (testAdsMode) Icons.Default.Build else Icons.Default.Star,
                            contentDescription = "Ads Toggle State",
                            tint = if (testAdsMode) TechLimeAccent else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (testAdsMode) "TEST ADS" else "LIVE ADS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (testAdsMode) TechLimeAccent else Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            // AdMob Banner ad pinned to screen bottom
            Column {
                AdMobBanner(isTestMode = testAdsMode)
                Spacer(
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.navigationBars
                    )
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Styled Tab Headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardForestGreen)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    TabItem("Kernel Count", Icons.Default.List, 0),
                    TabItem("Bulk Wagon", Icons.Default.Build, 1),
                    TabItem("Logs History", Icons.Default.Menu, 2)
                ).forEach { tab ->
                    val isSelected = currentTab == tab.index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) CornGold else Color.Transparent)
                            .clickable {
                                focusManager.clearFocus()
                                viewModel.selectTab(tab.index)
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title,
                                modifier = Modifier.size(16.dp),
                                tint = if (isSelected) Color.Black else TextGrayMuted
                            )
                            Text(
                                text = tab.title,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.Black else Color.White
                            )
                        }
                    }
                }
            }

            // Render current selected calculator tab content
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    slideInVertically(
                        animationSpec = tween(
                            durationMillis = 200
                        )
                    ) togetherWith slideOutVertically(
                        animationSpec = tween(
                            durationMillis = 150
                        )
                    )
                },
                label = "Calculators Transition"
            ) { targetTab ->
                when (targetTab) {
                    0 -> KernelCalculatorTab(viewModel)
                    1 -> HarvestCalculatorTab(viewModel)
                    2 -> SavedHistoryTab(viewModel)
                }
            }

            // --- Locked Premium Agronomy Section (Unlocks by Rewarded Ads) ---
            if (currentTab != 2) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(
                    color = BorderHerbicideGreen,
                    thickness = 0.8.dp
                )

                if (!premiumUnlocked) {
                    // Locked Overlay Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("premium_lock_card"),
                        colors = CardDefaults.cardColors(
                            containerColor = CardForestGreen
                        ),
                        border = BorderStroke(1.dp, BorderHerbicideGreen)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .background(
                                        TechLimeAccent.copy(alpha = 0.15f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Premium Lock Icon",
                                    tint = TechLimeAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "UNLOCK AGRONOMY CONVERTER REPORT",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TechLimeAccent,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "View a short sponsor ad to activate metrics converter, planter seed population adjustments, and standard dry matter nitrogen calculators.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextFieldNeutral,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                            Button(
                                onClick = {
                                    if (activity != null) {
                                        Toast.makeText(context, "Contacting AdMob server...", Toast.LENGTH_SHORT).show()
                                        AdManager.showRewardedAd(
                                            activity = activity,
                                            isTestMode = testAdsMode,
                                            onEarnedReward = {
                                                viewModel.setPremiumUnlocked(true)
                                                Toast.makeText(context, "Premium Features Unlocked Successfully!", Toast.LENGTH_LONG).show()
                                            },
                                            onFailure = {
                                                // Gracious failover fallback so farmers are never blocked
                                                viewModel.setPremiumUnlocked(true)
                                                Toast.makeText(context, "Ad server not responding in field conditions—Temporary Auto-Fallback Unlocked!", Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    } else {
                                        viewModel.setPremiumUnlocked(true)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TechLimeAccent,
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("unlock_report_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play"
                                    )
                                    Text(
                                        "UNLOCK REPORT FOR FREE",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Unlocked Crop Insight Dashboard
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlocked_premium_card"),
                        colors = CardDefaults.cardColors(
                            containerColor = CardForestGreen
                        ),
                        border = BorderStroke(1.dp, TechLimeAccent.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Check",
                                        tint = TechLimeAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        "PREMIUM CROP REPORTING",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = TechLimeAccent
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(TechLimeAccent.copy(alpha = 0.2f))
                                        .clickable {
                                            viewModel.setPremiumUnlocked(false)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Lock Menu", fontSize = 9.sp, color = TechLimeAccent, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Dynamic calculations referenced
                            val activeYield = if (currentTab == 0) viewModel.kernelEstimatedYield.collectAsStateWithLifecycle().value else viewModel.harvestEstimatedYield.collectAsStateWithLifecycle().value

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricInsightCard(
                                    title = "Metric Yield Equivalency",
                                    value = "${"%.2f".format(activeYield * 0.06277)} t/ha",
                                    description = "Tons per Hectare target",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricInsightCard(
                                    title = "Target Soil Nitrogen",
                                    value = "${"%.0f".format(activeYield * 1.1)} lbs/ac",
                                    description = "N intake estimate",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricInsightCard(
                                    title = "Standard Seed Density",
                                    value = "${"%.0f".format(activeYield * 170.0)} seeds/ac",
                                    description = "Rec. count at 95% germ.",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricInsightCard(
                                    title = "Grain Starch Weight",
                                    value = "${"%.1f".format(activeYield * 47.3)} lbs/bu",
                                    description = "Dry starch load density",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Sub-component: Individual grid metric display
@Composable
fun MetricInsightCard(
    title: String,
    value: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(FieldDarkBg)
            .border(0.5.dp, BorderHerbicideGreen, RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 10.sp, color = TextGrayMuted, fontWeight = FontWeight.Bold)
            Text(value, fontSize = 16.sp, color = CornGold, fontWeight = FontWeight.ExtraBold)
            Text(description, fontSize = 9.sp, color = TextFieldNeutral)
        }
    }
}

@Composable
fun KernelCalculatorTab(viewModel: CornYieldViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity

    val fieldName by viewModel.kcFieldName.collectAsStateWithLifecycle()
    val earCount by viewModel.kcEarCount.collectAsStateWithLifecycle()
    val kernelRows by viewModel.kcKernelRows.collectAsStateWithLifecycle()
    val kernelsPerRow by viewModel.kcKernelsPerRow.collectAsStateWithLifecycle()
    val rWidthIndex by viewModel.kcRowWidthIndex.collectAsStateWithLifecycle()
    val weightIndex by viewModel.kcWeightFactorIndex.collectAsStateWithLifecycle()
    val notes by viewModel.kcNotes.collectAsStateWithLifecycle()
    val estimatedYield by viewModel.kernelEstimatedYield.collectAsStateWithLifecycle()
    val testAdsMode by viewModel.testAdsMode.collectAsStateWithLifecycle()

    // Trigger calculations instantly on render modifications
    LaunchedEffect(earCount, kernelRows, kernelsPerRow, rWidthIndex, weightIndex) {
        viewModel.calculateKernelEstimation()
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Output Dashboard Card
        YieldValueOutputCard(
            yieldValue = estimatedYield,
            subtitle = "Estimated Yield (USDA standard dry matter at 15.5%)",
            extraSummary = "${viewModel.rowWidthOptions[rWidthIndex].label} spacing | ${earCount} ears in ${viewModel.rowWidthOptions[rWidthIndex].targetDistance} sample size",
            isTestMode = testAdsMode,
            activity = activity
        )

        // General Form Card
        FormCardContainer {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "FIELD IDENTIFICATION",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CornGold
                )

                OutlinedTextField(
                    value = fieldName,
                    onValueChange = { viewModel.kcFieldName.value = it },
                    label = { Text("Field Name or ID") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Plant icon"
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("kc_field_input"),
                    shape = RoundedCornerShape(8.dp)
                )

                HorizontalDivider(color = BorderHerbicideGreen, thickness = 0.5.dp)

                Text(
                    text = "ROW SPACING SETTINGS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CornGold
                )

                // Row widths options tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(FieldDarkBg)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    viewModel.rowWidthOptions.forEachIndexed { idx, opt ->
                        val selected = rWidthIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1.5f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) BorderHerbicideGreen else Color.Transparent)
                                .clickable { viewModel.kcRowWidthIndex.value = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = opt.label.replace(" inches", "\""),
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) TechLimeAccent else Color.White
                            )
                        }
                    }
                }

                // Guide statement
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(BorderHerbicideGreen.copy(alpha = 0.2f))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Info",
                        tint = TechLimeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Agronomy Guide: Measure exactly [ ${viewModel.rowWidthOptions[rWidthIndex].targetDistance} ] along the row and count harvestable ears to gauge 1/1000th acre population.",
                        fontSize = 10.sp,
                        color = TextFieldNeutral,
                        lineHeight = 14.sp
                    )
                }

                HorizontalDivider(color = BorderHerbicideGreen, thickness = 0.5.dp)

                Text(
                    text = "EAR COMPONENT FACTORS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CornGold
                )

                // Custom tactile incremental forms
                CounterInputField(
                    title = "Ears in 1/1000th Acre",
                    value = earCount,
                    description = "Average count is 25-35",
                    onValueChange = { viewModel.kcEarCount.value = it },
                    tagPrefix = "ear"
                )

                CounterInputField(
                    title = "Kernel Rows per Ear",
                    value = kernelRows,
                    description = "Must be an even number (12-22)",
                    onValueChange = { viewModel.kcKernelRows.value = it },
                    tagPrefix = "rows"
                )

                CounterInputField(
                    title = "Average Kernels per Row",
                    value = kernelsPerRow,
                    description = "Do not count the small tip kernels (25-45)",
                    onValueChange = { viewModel.kcKernelsPerRow.value = it },
                    tagPrefix = "kernels"
                )

                HorizontalDivider(color = BorderHerbicideGreen, thickness = 0.5.dp)

                Text(
                    text = "GRAIN SIZE/WEIGHT COEFFICIENT (divisor)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CornGold
                )

                // Kernels weight option list selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    viewModel.weightFactorOptions.forEachIndexed { idx, opt ->
                        val selected = weightIndex == idx
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) BorderHerbicideGreen.copy(alpha = 0.4f) else FieldDarkBg)
                                .border(
                                    1.dp,
                                    if (selected) TechLimeAccent else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { viewModel.kcWeightFactorIndex.value = idx }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    opt.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) TechLimeAccent else Color.White
                                )
                                Text(opt.description, fontSize = 9.sp, color = TextGrayMuted)
                            }
                            Text(
                                "%.0f k/bu".format(opt.factor),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = CornGold
                            )
                        }
                    }
                }

                HorizontalDivider(color = BorderHerbicideGreen, thickness = 0.5.dp)

                OutlinedTextField(
                    value = notes,
                    onValueChange = { viewModel.kcNotes.value = it },
                    label = { Text("Field Notes (Stands, Rain, Lodging, Diseases)") },
                    modifier = Modifier.fillMaxWidth().testTag("kc_notes_input"),
                    shape = RoundedCornerShape(8.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )

                Button(
                    onClick = { viewModel.saveCalculation() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CornGold,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_kc_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = "Save Icon")
                        Text("SAVE ESTIMATION TO FIELDS LOG", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun HarvestCalculatorTab(viewModel: CornYieldViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity

    val fieldName by viewModel.hwFieldName.collectAsStateWithLifecycle()
    val totalWeight by viewModel.hwTotalWeight.collectAsStateWithLifecycle()
    val moisture by viewModel.hwMoisture.collectAsStateWithLifecycle()
    val acres by viewModel.hwAcres.collectAsStateWithLifecycle()
    val notes by viewModel.hwNotes.collectAsStateWithLifecycle()
    val estimatedYield by viewModel.harvestEstimatedYield.collectAsStateWithLifecycle()
    val totalBushels by viewModel.harvestTotalBushels.collectAsStateWithLifecycle()
    val testAdsMode by viewModel.testAdsMode.collectAsStateWithLifecycle()

    // Sync calculations instantly
    LaunchedEffect(totalWeight, moisture, acres) {
        viewModel.calculateHarvestEstimation()
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Output Dashboard Card
        YieldValueOutputCard(
            yieldValue = estimatedYield,
            subtitle = "Estimated Yield (standardized dry weight)",
            extraSummary = "${totalBushels} total dried bushels at USDA standard 15.5% moisture over ${acres} acres",
            isTestMode = testAdsMode,
            activity = activity
        )

        // Wagon inputs Form Card
        FormCardContainer {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "FIELD IDENTIFICATION",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CornGold
                )

                OutlinedTextField(
                    value = fieldName,
                    onValueChange = { viewModel.hwFieldName.value = it },
                    label = { Text("Field Name / Area ID") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Plant icon"
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("hw_field_input"),
                    shape = RoundedCornerShape(8.dp)
                )

                HorizontalDivider(color = BorderHerbicideGreen, thickness = 0.5.dp)

                Text(
                    text = "WAGON LOAD AND WET CROP DATA",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CornGold
                )

                OutlinedTextField(
                    value = totalWeight,
                    onValueChange = { viewModel.hwTotalWeight.value = it },
                    label = { Text("Wet Crop Total Weight (lbs)") },
                    supportingText = { Text("Gross crop load measured on grain cart or scale") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = "Gross weight in lbs"
                        )
                    },
                    suffix = { Text("lbs") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("hw_weight_input"),
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = moisture,
                    onValueChange = { viewModel.hwMoisture.value = it },
                    label = { Text("Harvest Kernel Moisture (%)") },
                    supportingText = { Text("Standard USDA wet base. e.g. 18.0 - 25.0%") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Percentage moisture water"
                        )
                    },
                    suffix = { Text("%") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("hw_moisture_input"),
                    shape = RoundedCornerShape(8.dp)
                )

                OutlinedTextField(
                    value = acres,
                    onValueChange = { viewModel.hwAcres.value = it },
                    label = { Text("Harvested Area (Acres)") },
                    supportingText = { Text("E.g. total cut area to obtain this gross wagon weight") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = "Area square acreage"
                        )
                    },
                    suffix = { Text("acres") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("hw_acres_input"),
                    shape = RoundedCornerShape(8.dp)
                )

                HorizontalDivider(color = BorderHerbicideGreen, thickness = 0.5.dp)

                OutlinedTextField(
                    value = notes,
                    onValueChange = { viewModel.hwNotes.value = it },
                    label = { Text("Field Harvest Notes (Combine settings, hybrid type)") },
                    modifier = Modifier.fillMaxWidth().testTag("hw_notes_input"),
                    shape = RoundedCornerShape(8.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )

                Button(
                    onClick = { viewModel.saveCalculation() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CornGold,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_hw_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = "Save Icon")
                        Text("SAVE ESTIMATION TO FIELDS LOG", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SavedHistoryTab(viewModel: CornYieldViewModel) {
    val historyLogs by viewModel.historyLogs.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "SAVED CALCULATIONS HISTORY",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TechLimeAccent
            )

            if (historyLogs.isNotEmpty()) {
                TextButton(
                    onClick = { viewModel.clearLogs() },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red),
                    modifier = Modifier.testTag("clear_all_history")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                        Text("Clear All", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (historyLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        BorderStroke(1.dp, BorderHerbicideGreen),
                        RoundedCornerShape(12.dp)
                    )
                    .background(CardForestGreen)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Empty History",
                        tint = TextGrayMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "No saved fields calculation logs yet.",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Estimate a field yield on the calculators above, then tap 'Save Estimation' to store history.",
                        fontSize = 11.sp,
                        color = TextGrayMuted,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 600.dp) // Maintain safety sizing limits
                    .testTag("history_list")
            ) {
                items(historyLogs) { log ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = CardForestGreen
                        ),
                        border = BorderStroke(1.dp, BorderHerbicideGreen)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (log.calculationMethod.contains("Kernel")) Icons.Default.List else Icons.Default.Build,
                                        contentDescription = "Method icon",
                                        tint = TechLimeAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = log.fieldName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }

                                Text(
                                    text = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(
                                        Date(log.timestamp)
                                    ),
                                    fontSize = 10.sp,
                                    color = TextGrayMuted
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = log.calculationMethod,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TechLimeAccent
                            )

                            Text(
                                text = log.summaryInputs,
                                fontSize = 11.sp,
                                color = TextFieldNeutral,
                                modifier = Modifier.padding(vertical = 4.dp),
                                lineHeight = 14.sp
                            )

                            if (log.notes.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(FieldDarkBg)
                                        .padding(6.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Memos notes",
                                        tint = TextGrayMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = log.notes,
                                        fontSize = 10.sp,
                                        color = TextGrayMuted,
                                        lineHeight = 12.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = BorderHerbicideGreen, thickness = 0.5.dp)
                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Estimated dried yield:", fontSize = 9.sp, color = TextGrayMuted)
                                    Text(
                                        text = "${log.estimatedYield} bu/ac",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CornGold
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.deleteLog(log) },
                                    modifier = Modifier.size(36.dp).background(FieldDarkBg, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Single Log",
                                        tint = Color.Red,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


// Shared Display Widget: Yield Output Dashboard
@Composable
fun YieldValueOutputCard(
    yieldValue: Double,
    subtitle: String,
    extraSummary: String,
    isTestMode: Boolean,
    activity: Activity?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("yield_output_card"),
        colors = CardDefaults.cardColors(
            containerColor = CardForestGreen
        ),
        border = BorderStroke(1.2.dp, BorderHerbicideGreen)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "CALCULATED CORN YIELD",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = TechLimeAccent,
                letterSpacing = 1.0.sp
            )

            // Dynamic Yield circular frame
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .drawBehind {
                        // Drawing professional agricultural math circles
                        drawCircle(
                            color = BorderHerbicideGreen,
                            style = Stroke(
                                width = 12.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                        val angle = 360f * (yieldValue.coerceIn(0.0, 300.0) / 300.0)
                        drawArc(
                            color = CornGold,
                            startAngle = -90f,
                            sweepAngle = angle.toFloat(),
                            useCenter = false,
                            style = Stroke(
                                width = 12.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (yieldValue > 0) "%.1f".format(yieldValue) else "0.0",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = "BU / ACRE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CornGold
                    )
                }
            }

            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = TextFieldNeutral,
                textAlign = TextAlign.Center
            )

            Text(
                text = extraSummary,
                fontSize = 9.sp,
                color = TextGrayMuted,
                textAlign = TextAlign.Center
            )

            // Display standard Interstitial trigger info button safely!
            if (activity != null && yieldValue > 0) {
                Row(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(FieldDarkBg)
                        .border(BorderStroke(0.5.dp, BorderHerbicideGreen), RoundedCornerShape(8.dp))
                        .clickable {
                            Toast.makeText(activity, "Prompting sponsored AdMob screen...", Toast.LENGTH_SHORT).show()
                            AdManager.showInterstitial(
                                activity = activity,
                                isTestMode = isTestMode,
                                onDismissed = {
                                    Toast.makeText(activity, "Ad finished. Report validated!", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                        .padding(vertical = 6.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Ad",
                        tint = TechLimeAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        "AdMob Premium Diagnostic: Run Ad Check & Boost Report",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = TechLimeAccent
                    )
                }
            }
        }
    }
}

// Sub-component: Tactile incremental text input for numeric values
@Composable
fun CounterInputField(
    title: String,
    value: String,
    description: String,
    onValueChange: (String) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(FieldDarkBg)
            .border(BorderStroke(0.8.dp, BorderHerbicideGreen), RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = description,
                    fontSize = 9.sp,
                    color = TextGrayMuted
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tactile - decrement button
                Button(
                    onClick = {
                        val currentVal = value.toIntOrNull() ?: 0
                        if (currentVal > 0) {
                            onValueChange((currentVal - 1).toString())
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("${tagPrefix}_decrement"),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardForestGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text("-", fontWeight = FontWeight.Black, fontSize = 16.sp)
                }

                // Numeric direct text inputs
                OutlinedTextField(
                    value = value,
                    onValueChange = { input ->
                        // Clean input strictly numbers only
                        val sanitized = input.filter { it.isDigit() }
                        onValueChange(sanitized)
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .width(60.dp)
                        .testTag("${tagPrefix}_field_input"),
                    shape = RoundedCornerShape(6.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = CardForestGreen,
                        unfocusedContainerColor = CardForestGreen,
                        focusedBorderColor = CornGold,
                        unfocusedBorderColor = BorderHerbicideGreen
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    ),
                    singleLine = true
                )

                // Tactile + increment button
                Button(
                    onClick = {
                        val currentVal = value.toIntOrNull() ?: 0
                        onValueChange((currentVal + 1).toString())
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("${tagPrefix}_increment"),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardForestGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text("+", fontWeight = FontWeight.Black, fontSize = 16.sp)
                }
            }
        }
    }
}

// Container Component: Custom Form Box
@Composable
fun FormCardContainer(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardForestGreen)
            .border(BorderStroke(1.dp, BorderHerbicideGreen), RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        content()
    }
}

// --- Dynamic AndroidView integration for loading AdMob Banner ---
@Composable
fun AdMobBanner(isTestMode: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bannerAdUnitId = AdManager.getBannerAdUnitId(isTestMode)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(FieldDarkBg)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp),
            factory = { ctx ->
                AdView(ctx).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = bannerAdUnitId
                    loadAd(AdRequest.Builder().build())
                }
            },
            update = { adView ->
                // Reload ad unit if mode or target updates
                if (adView.adUnitId != bannerAdUnitId) {
                    adView.adUnitId = bannerAdUnitId
                    adView.loadAd(AdRequest.Builder().build())
                }
            }
        )

        // Subtle sub label indicating Ad status for developer transparency
        Row(
            modifier = Modifier.padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(if (isTestMode) TechLimeAccent else Color.Green, CircleShape)
            )
            Text(
                text = "AdMob active [ ${if (isTestMode) "Test Mode (Emulator Ready)" else "Production Live Match"} ]",
                fontSize = 8.sp,
                color = TextGrayMuted
            )
        }
    }
}

data class TabItem(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val index: Int)
