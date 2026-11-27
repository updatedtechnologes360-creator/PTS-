package com.primetechsystems.pts

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

val NavyPrimary = Color(0xFF0B1F3A)
val CyanAccent = Color(0xFF00B4D8)
val GoldAccent = Color(0xFFFFB703)
val GreenIncome = Color(0xFF0E9F6E)
val RedExpense = Color(0xFFE02424)
val BgLight = Color(0xFFF3F6FA)

data class TransactionItem(
    val id: String,
    val type: String, // "INCOME" or "EXPENSE"
    val title: String,
    val categoryOrClient: String,
    val project: String,
    val amountAed: Double,
    val date: String,
    val paymentMethod: String
)

data class ProjectItem(
    val id: String,
    val name: String,
    val client: String,
    val location: String,
    val contractAed: Double,
    val status: String
)

data class LabourItem(
    val id: String,
    val name: String,
    val phone: String,
    val dailyRateAed: Double,
    val workingDays: Int,
    val paidAed: Double
) {
    val totalEarned: Double get() = dailyRateAed * workingDays
    val remaining: Double get() = totalEarned - paidAed
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = NavyPrimary,
                    secondary = CyanAccent,
                    background = BgLight,
                    surface = Color.White
                )
            ) {
                PtsAppRoot()
            }
        }
    }
}

@Composable
fun PtsAppRoot() {
    val context = LocalContext.current
    var isLoggedIn by remember { mutableStateOf(false) }
    var currentUserRole by remember { mutableStateOf("Admin") }

    if (!isLoggedIn) {
        LoginScreen(
            onLoginSuccess = { role ->
                currentUserRole = role
                isLoggedIn = true
            }
        )
    } else {
        MainBusinessApp(
            context = context,
            userRole = currentUserRole,
            onLogout = { isLoggedIn = false }
        )
    }
}

@Composable
fun LoginScreen(onLoginSuccess: (String) -> Unit) {
    var username by remember { mutableStateOf("admin") }
    var password by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyPrimary)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.pts_logo),
            contentDescription = "PTS Logo",
            modifier = Modifier.size(110.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "PRIME TECH SYSTEMS",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Abu Dhabi, UAE • Business Management (AED)",
            color = CyanAccent,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(28.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Sign In", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = NavyPrimary)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (Default: 1234)") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                if (errorMsg.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMsg, color = RedExpense, fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = {
                        when {
                            username.trim().equals("admin", true) && password == "1234" -> onLoginSuccess("Admin")
                            username.trim().equals("accountant", true) && password == "1234" -> onLoginSuccess("Accountant")
                            username.trim().equals("supervisor", true) && password == "1234" -> onLoginSuccess("Supervisor")
                            else -> errorMsg = "Invalid credentials. Use admin / 1234"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) {
                    Text("LOGIN TO PTS", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainBusinessApp(context: Context, userRole: String, onLogout: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val transactions = remember { mutableStateListOf<TransactionItem>().apply { addAll(loadTransactions(context)) } }
    val projects = remember { mutableStateListOf<ProjectItem>().apply { addAll(loadProjects(context)) } }
    val labours = remember { mutableStateListOf<LabourItem>().apply { addAll(loadLabours(context)) } }

    var showAddDialog by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.pts_logo),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Prime Tech Systems", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Abu Dhabi • Role: $userRole", fontSize = 11.sp, color = CyanAccent)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.Logout, contentDescription = "Logout", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyPrimary)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Dashboard, null) },
                    label = { Text("Dashboard") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.AccountBalanceWallet, null) },
                    label = { Text("Accounts") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Business, null) },
                    label = { Text("Projects") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Engineering, null) },
                    label = { Text("Labour") }
                )
            }
        },
        floatingActionButton = {
            if (selectedTab in 0..3) {
                FloatingActionButton(
                    onClick = {
                        showAddDialog = when (selectedTab) {
                            0, 1 -> "TRANSACTION"
                            2 -> "PROJECT"
                            else -> "LABOUR"
                        }
                    },
                    containerColor = CyanAccent,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize().background(BgLight)) {
            when (selectedTab) {
                0 -> DashboardTab(transactions, projects, labours)
                1 -> AccountsTab(transactions) { item ->
                    transactions.remove(item)
                    saveTransactions(context, transactions)
                }
                2 -> ProjectsTab(projects) { item ->
                    projects.remove(item)
                    saveProjects(context, projects)
                }
                3 -> LabourTab(labours) { updated ->
                    val idx = labours.indexOfFirst { it.id == updated.id }
                    if (idx >= 0) {
                        labours[idx] = updated
                        saveLabours(context, labours)
                    }
                }
            }
        }

        if (showAddDialog == "TRANSACTION") {
            AddTransactionDialog(
                onDismiss = { showAddDialog = null },
                onSave = { newItem ->
                    transactions.add(0, newItem)
                    saveTransactions(context, transactions)
                    showAddDialog = null
                }
            )
        } else if (showAddDialog == "PROJECT") {
            AddProjectDialog(
                onDismiss = { showAddDialog = null },
                onSave = { newProj ->
                    projects.add(0, newProj)
                    saveProjects(context, projects)
                    showAddDialog = null
                }
            )
        } else if (showAddDialog == "LABOUR") {
            AddLabourDialog(
                onDismiss = { showAddDialog = null },
                onSave = { newLab ->
                    labours.add(0, newLab)
                    saveLabours(context, labours)
                    showAddDialog = null
                }
            )
        }
    }
}

@Composable
fun DashboardTab(
    transactions: List<TransactionItem>,
    projects: List<ProjectItem>,
    labours: List<LabourItem>
) {
    val totalIncome = transactions.filter { it.type == "INCOME" }.sumOf { it.amountAed }
    val totalExpense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amountAed }
    val netProfit = totalIncome - totalExpense
    val labourDue = labours.sumOf { it.remaining }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("NET PROFIT / BALANCE", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "AED %.2f".format(netProfit),
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Total Income", color = Color.LightGray, fontSize = 12.sp)
                            Text("AED %.2f".format(totalIncome), color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Total Expenses", color = Color.LightGray, fontSize = 12.sp)
                            Text("AED %.2f".format(totalExpense), color = Color(0xFFF87171), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Active Projects", "${projects.size}", NavyPrimary, Modifier.weight(1f))
                StatCard("Total Labours", "${labours.size}", CyanAccent, Modifier.weight(1f))
                StatCard("Labour Due", "AED %.0f".format(labourDue), GoldAccent, Modifier.weight(1f))
            }
        }

        item {
            Text("Recent Transactions", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NavyPrimary)
        }

        if (transactions.isEmpty()) {
            item {
                Text("No records yet. Tap + button to add Income or Expense.", color = Color.Gray)
            }
        } else {
            items(transactions.take(10)) { item ->
                TransactionRowCard(item = item, onDelete = null)
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, fontSize = 11.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
fun TransactionRowCard(item: TransactionItem, onDelete: (() -> Unit)?) {
    val isIncome = item.type == "INCOME"
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("${item.categoryOrClient} • ${item.project}", fontSize = 12.sp, color = Color.Gray)
                Text("${item.date} • ${item.paymentMethod}", fontSize = 11.sp, color = Color.Gray)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isIncome) "+" else "-"} AED %.2f".format(item.amountAed),
                    color = if (isIncome) GreenIncome else RedExpense,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AccountsTab(transactions: List<TransactionItem>, onDelete: (TransactionItem) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Income & Expense Ledger (AED)", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = NavyPrimary)
        }
        items(transactions) { item ->
            TransactionRowCard(item = item, onDelete = { onDelete(item) })
        }
    }
}

@Composable
fun ProjectsTab(projects: List<ProjectItem>, onDelete: (ProjectItem) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("CCTV, Security & IT Projects", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = NavyPrimary)
        }
        items(projects) { proj ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(proj.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NavyPrimary)
                        Text("Client: ${proj.client} | Site: ${proj.location}", fontSize = 12.sp, color = Color.Gray)
                        Text("Contract: AED %.2f • ${proj.status}".format(proj.contractAed), fontSize = 13.sp, color = GreenIncome, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(onClick = { onDelete(proj) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun LabourTab(labours: List<LabourItem>, onUpdate: (LabourItem) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Labour Accounts & Ledger", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = NavyPrimary)
        }
        items(labours) { lab ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(lab.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NavyPrimary)
                        Text("Rate: AED %.0f/day".format(lab.dailyRateAed), fontSize = 12.sp, color = CyanAccent, fontWeight = FontWeight.Bold)
                    }
                    Text("Phone: ${lab.phone} • Worked: ${lab.workingDays} days", fontSize = 12.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                    
