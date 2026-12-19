package dz.budgetpro

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private val BG = Color(0xFF0D1218)
private val PANEL = Color(0xFF18232E)
private val PANEL2 = Color(0xFF202E3A)
private val GOLD = Color(0xFFD4AD72)
private val GREEN = Color(0xFF63C69A)
private val MUTED = Color(0xFFAAB5C0)
private val RED = Color(0xFFE47F7F)

data class Cat(val name: String, val limit: Double)
data class Tx(val id: Long, val title: String, val category: String, val amount: Double, val date: String, val type: String)
data class Goal(val name: String, val target: Double, val saved: Double)
data class Bill(val name: String, val amount: Double, val dueDay: Int, val paid: Boolean)

private val defaultCats = listOf(
    Cat("Logement", 15000.0), Cat("Alimentation", 18000.0), Cat("Transport", 6000.0),
    Cat("Factures", 6000.0), Cat("Famille", 10000.0), Cat("Santé", 3000.0),
    Cat("Éducation", 3000.0), Cat("Vêtements", 4000.0), Cat("Loisirs", 3000.0),
    Cat("Abonnements", 2000.0), Cat("Épargne", 10000.0), Cat("Autres", 5000.0)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BudgetPro(this) }
    }
}

private fun fmt(v: Double) = NumberFormat.getIntegerInstance(Locale.FRANCE).format(v) + " DA"
private fun readCats(p: android.content.SharedPreferences): List<Cat> = try {
    val a = JSONArray(p.getString("cats", null) ?: returnDefaultCats())
    (0 until a.length()).map { val o=a.getJSONObject(it); Cat(o.getString("name"),o.getDouble("limit")) }
} catch (_: Exception) { defaultCats }
private fun returnDefaultCats() = JSONArray().apply { defaultCats.forEach { put(JSONObject().put("name",it.name).put("limit",it.limit)) } }.toString()
private fun readTx(p: android.content.SharedPreferences): List<Tx> = try {
    val a=JSONArray(p.getString("tx", "[]"))
    (0 until a.length()).map { val o=a.getJSONObject(it); Tx(o.getLong("id"),o.getString("title"),o.getString("category"),o.getDouble("amount"),o.getString("date"),o.getString("type")) }
} catch (_: Exception) { emptyList() }
private fun readGoals(p: android.content.SharedPreferences): List<Goal> = try {
    val a=JSONArray(p.getString("goals","[]"))
    (0 until a.length()).map { val o=a.getJSONObject(it); Goal(o.getString("name"),o.getDouble("target"),o.getDouble("saved")) }
} catch (_: Exception) { emptyList() }
private fun readBills(p: android.content.SharedPreferences): List<Bill> = try {
    val a=JSONArray(p.getString("bills","[]"))
    (0 until a.length()).map { val o=a.getJSONObject(it); Bill(o.getString("name"),o.getDouble("amount"),o.getInt("day"),o.getBoolean("paid")) }
} catch (_: Exception) { emptyList() }

@Composable
fun BudgetPro(context: Context) {
    val prefs = remember { context.getSharedPreferences("budget_pro_v2", Context.MODE_PRIVATE) }
    var salary by remember { mutableStateOf(prefs.getString("salary","80000") ?: "80000") }
    var cats by remember { mutableStateOf(readCats(prefs)) }
    var txs by remember { mutableStateOf(readTx(prefs)) }
    var goals by remember { mutableStateOf(readGoals(prefs)) }
    var bills by remember { mutableStateOf(readBills(prefs)) }
    var page by remember { mutableStateOf("Accueil") }
    var month by remember { mutableStateOf(YearMonth.now().toString()) }
    var showAdd by remember { mutableStateOf(false) }
    var showGoal by remember { mutableStateOf(false) }
    var showBill by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf(prefs.getString("pin","") ?: "") }
    var unlocked by remember { mutableStateOf(pin.isEmpty()) }
    var pinEntry by remember { mutableStateOf("") }
    var pinDialog by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf("") }

    fun saveAll() {
        prefs.edit().putString("salary",salary)
            .putString("cats",JSONArray().apply { cats.forEach { put(JSONObject().put("name",it.name).put("limit",it.limit)) } }.toString())
            .putString("tx",JSONArray().apply { txs.forEach { put(JSONObject().put("id",it.id).put("title",it.title).put("category",it.category).put("amount",it.amount).put("date",it.date).put("type",it.type)) } }.toString())
            .putString("goals",JSONArray().apply { goals.forEach { put(JSONObject().put("name",it.name).put("target",it.target).put("saved",it.saved)) } }.toString())
            .putString("bills",JSONArray().apply { bills.forEach { put(JSONObject().put("name",it.name).put("amount",it.amount).put("day",it.dueDay).put("paid",it.paid)) } }.toString())
            .apply()
    }
    val monthTx = txs.filter { it.date.startsWith(month) }
    val out = monthTx.filter { it.type=="Dépense" }.sumOf { it.amount }
    val extra = monthTx.filter { it.type=="Revenu" }.sumOf { it.amount }
    val totalIncome = (salary.toDoubleOrNull() ?: 0.0) + extra
    val remaining = totalIncome - out
    val monthName = try { YearMonth.parse(month).month.getDisplayName(java.time.format.TextStyle.FULL, Locale.FRENCH).replaceFirstChar { it.uppercase() } + " " + month.take(4) } catch (_: Exception) { month }

    MaterialTheme(colorScheme = darkColorScheme(background=BG,surface=PANEL,primary=GOLD,secondary=GREEN,onBackground=Color.White,onSurface=Color.White)) {
        if (!unlocked) {
            Column(Modifier.fillMaxSize().background(BG).padding(24.dp), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Center) {
                Icon(Icons.Default.Lock,null,tint=GOLD,modifier=Modifier.size(48.dp))
                Text("BUDGET PRO",fontSize=25.sp,fontWeight=FontWeight.Bold)
                Text("Entre ton code PIN",color=MUTED)
                OutlinedTextField(pinEntry,{pinEntry=it.filter(Char::isDigit).take(6)},label={Text("Code PIN")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.NumberPassword))
                Button(onClick={if(pinEntry==pin){unlocked=true;pinEntry=""}else pinEntry=""},colors=ButtonDefaults.buttonColors(containerColor=GOLD,contentColor=BG)){Text("Déverrouiller")}
            }
            return@MaterialTheme
        }
        Scaffold(
            containerColor=BG,
            topBar={
                Row(Modifier.fillMaxWidth().background(BG).padding(horizontal=18.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically) {
                    Surface(color=GOLD,shape=RoundedCornerShape(12.dp),modifier=Modifier.size(42.dp)){Box(contentAlignment=Alignment.Center){Icon(Icons.Default.AccountBalanceWallet,null,tint=BG)}}
                    Spacer(Modifier.width(10.dp))
                    Column { Text("BUDGET PRO",fontSize=20.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.sp); Text("FINANCE PERSONNELLE",fontSize=9.sp,color=MUTED,letterSpacing=1.sp) }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick={page="Paramètres"}) { Icon(Icons.Default.Settings,null,tint=GOLD) }
                }
            },
            bottomBar={
                NavigationBar(containerColor=PANEL) {
                    val nav=listOf("Accueil" to Icons.Default.Home,"Opérations" to Icons.Default.SwapHoriz,"Budgets" to Icons.Default.PieChart,"Objectifs" to Icons.Default.Flag,"Plus" to Icons.Default.GridView)
                    nav.forEach { (label,icon) ->
                        NavigationBarItem(selected=page==label,onClick={page=label},icon={Icon(icon,null)},label={Text(label,fontSize=9.sp)},
                            colors=NavigationBarItemDefaults.colors(selectedIconColor=GOLD,selectedTextColor=GOLD,indicatorColor=PANEL2,unselectedIconColor=MUTED,unselectedTextColor=MUTED))
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=16.dp)) {
                when(page) {
                    "Accueil" -> Dashboard(monthName,month,{month=it},salary,{salary=it;saveAll()},totalIncome,out,remaining,cats,monthTx,{showAdd=true})
                    "Opérations" -> OperationsPage(monthTx,{showAdd=true},{id->txs=txs.filterNot{it.id==id};saveAll()})
                    "Budgets" -> BudgetsPage(salary,{salary=it;saveAll()},cats,{i,v->cats=cats.toMutableList().also{it[i]=it[i].copy(limit=v)};saveAll()},monthTx)
                    "Objectifs" -> GoalsPage(goals,{showGoal=true},{i,v->goals=goals.toMutableList().also{it[i]=it[i].copy(saved=v)};saveAll()})
                    "Plus" -> MorePage({page="Factures"},{page="Rapports"},{page="Paramètres"},{page="Historique"})
                    "Factures" -> BillsPage(bills,{showBill=true},{i->bills=bills.toMutableList().also{it[i]=it[i].copy(paid=!it[i].paid)};saveAll()})
                    "Rapports" -> ReportsPage(monthName,totalIncome,out,monthTx,cats)
                    "Historique" -> HistoryPage(txs)
                    else -> SettingsPage(pin.isNotEmpty(),{pinDialog=true},{salary="80000";cats=defaultCats;txs=emptyList();goals=emptyList();bills=emptyList();saveAll();toast="Données réinitialisées"},{month=YearMonth.now().toString()})
                }
                if(toast.isNotBlank()) { Text(toast,color=GREEN,fontSize=12.sp); toast="" }
            }
        }
        if(showAdd) {
            var title by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }
            var cat by remember { mutableStateOf(cats.firstOrNull()?.name ?: "Autres") }
            var type by remember { mutableStateOf("Dépense") }; var date by remember { mutableStateOf(LocalDate.now().toString()) }
            var expanded by remember { mutableStateOf(false) }
            AlertDialog(onDismissRequest={showAdd=false},title={Text("Nouvelle opération")},
                text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title,{title=it},label={Text("Libellé")},singleLine=true)
                    OutlinedTextField(amount,{amount=it},label={Text("Montant (DA)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
                    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){FilterChip(type=="Dépense",{type="Dépense"},label={Text("Dépense")});FilterChip(type=="Revenu",{type="Revenu"},label={Text("Revenu")})}
                    Box { OutlinedButton(onClick={expanded=true}){Text(cat);Icon(Icons.Default.ArrowDropDown,null)};DropdownMenu(expanded,{expanded=false}){cats.forEach{DropdownMenuItem(text={Text(it.name)},onClick={cat=it.name;expanded=false})}} }
                    OutlinedTextField(date,{date=it},label={Text("Date AAAA-MM-JJ")},singleLine=true)
                }},
                confirmButton={TextButton(onClick={val n=amount.toDoubleOrNull();if(n!=null&&n>0){txs=listOf(Tx(System.currentTimeMillis(),title.ifBlank{cat},cat,n,date,type))+txs;if(type=="Dépense"&&date.startsWith(month)){/* dashboard uses transactions */};saveAll();showAdd=false}}){Text("Enregistrer",color=GOLD)}},
                dismissButton={TextButton(onClick={showAdd=false}){Text("Annuler")}},containerColor=PANEL)
        }
        if(showGoal) {
            var name by remember { mutableStateOf("") }; var target by remember { mutableStateOf("") }
            AlertDialog(onDismissRequest={showGoal=false},title={Text("Nouvel objectif d'épargne")},
                text={Column { OutlinedTextField(name,{name=it},label={Text("Nom de l'objectif")});OutlinedTextField(target,{target=it},label={Text("Montant cible (DA)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number)) }},
                confirmButton={TextButton(onClick={val n=target.toDoubleOrNull();if(name.isNotBlank()&&n!=null&&n>0){goals=goals+Goal(name,n,0.0);saveAll();showGoal=false}}){Text("Créer",color=GOLD)}},
                dismissButton={TextButton(onClick={showGoal=false}){Text("Annuler")}},containerColor=PANEL)
        }
        if(showBill) {
            var name by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }; var day by remember { mutableStateOf("5") }
            AlertDialog(onDismissRequest={showBill=false},title={Text("Ajouter une facture récurrente")},
                text={Column { OutlinedTextField(name,{name=it},label={Text("Nom")});OutlinedTextField(amount,{amount=it},label={Text("Montant (DA)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(day,{day=it},label={Text("Jour d'échéance")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number)) }},
                confirmButton={TextButton(onClick={val n=amount.toDoubleOrNull();val d=day.toIntOrNull();if(name.isNotBlank()&&n!=null&&n>0&&d!=null&&d in 1..31){bills=bills+Bill(name,n,d,false);saveAll();showBill=false}}){Text("Ajouter",color=GOLD)}},
                dismissButton={TextButton(onClick={showBill=false}){Text("Annuler")}},containerColor=PANEL)
        }
        if(pinDialog) {
            var newPin by remember { mutableStateOf("") }
            AlertDialog(onDismissRequest={pinDialog=false},title={Text("Code PIN")},text={OutlinedTextField(newPin,{newPin=it.filter(Char::isDigit).take(6)},label={Text("4 à 6 chiffres")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.NumberPassword))},
                confirmButton={TextButton(onClick={if(newPin.length in 4..6){pin=newPin;prefs.edit().putString("pin",pin).apply();pinDialog=false}}){Text("Enregistrer",color=GOLD)}},
                dismissButton={TextButton(onClick={pinDialog=false}){Text("Annuler")}},containerColor=PANEL)
        }
    }
}

@Composable fun PageTitle(t:String,s:String){Column(Modifier.padding(top=5.dp,bottom=12.dp)){Text(t,fontSize=23.sp,fontWeight=FontWeight.Bold);Text(s,color=MUTED,fontSize=12.sp)}}
@Composable fun PanelCard(content:@Composable ColumnScope.()->Unit){Card(colors=CardDefaults.cardColors(containerColor=PANEL),shape=RoundedCornerShape(17.dp)){Column(Modifier.fillMaxWidth().padding(15.dp),content=content)}}
@Composable fun Dashboard(monthName:String,month:String,onMonth:(String)->Unit,salary:String,onSalary:(String)->Unit,income:Double,spent:Double,remaining:Double,cats:List<Cat>,txs:List<Tx>,onAdd:()->Unit){
    LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=16.dp)){
        item{PageTitle("Tableau de bord","Vue générale de tes finances personnelles")}
        item{PanelCard{
            Text(monthName.uppercase(),color=GOLD,fontSize=10.sp,letterSpacing=1.sp)
            Text("SOLDE DISPONIBLE",color=MUTED,fontSize=11.sp)
            Text(fmt(remaining),fontSize=29.sp,fontWeight=FontWeight.Bold,color=if(remaining>=0)GREEN else RED)
            HorizontalDivider(color=Color(0xFF3A4652),modifier=Modifier.padding(vertical=10.dp))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column{Text("Revenus",color=MUTED,fontSize=11.sp);Text(fmt(income),fontWeight=FontWeight.SemiBold)};Column(horizontalAlignment=Alignment.End){Text("Dépenses",color=MUTED,fontSize=11.sp);Text(fmt(spent),fontWeight=FontWeight.SemiBold)}}
        }}
        item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){PanelCard{Text("Salaire mensuel",color=MUTED,fontSize=10.sp);OutlinedTextField(salary,onSalary,singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));Text("DA",color=GOLD,fontSize=10.sp)};PanelCard{Text("Mois",color=MUTED,fontSize=10.sp);OutlinedTextField(month,onMonth,singleLine=true);Text("Format AAAA-MM",color=GOLD,fontSize=10.sp)}}}
        item{Button(onClick=onAdd,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=GOLD,contentColor=BG)){Icon(Icons.Default.Add,null);Text("Ajouter une opération")}}
        item{Text("Budget par catégorie",fontWeight=FontWeight.Bold,fontSize=17.sp)}
        items(cats){c->PanelCard{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(c.name,fontWeight=FontWeight.SemiBold);Text(fmt(c.limit),color=GOLD)};Text("Dépenses enregistrées : ${fmt(txs.filter{it.category==c.name&&it.type=="Dépense"}.sumOf{it.amount})}",color=MUTED,fontSize=11.sp)}}
        item{Text("Dernières opérations",fontWeight=FontWeight.Bold,fontSize=17.sp)}
        items(txs.take(4)){t->PanelCard{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column{Text(t.title,fontWeight=FontWeight.SemiBold);Text("${t.category} • ${t.date}",color=MUTED,fontSize=10.sp)};Text((if(t.type=="Dépense")"-" else "+")+fmt(t.amount),color=if(t.type=="Dépense")RED else GREEN,fontWeight=FontWeight.Bold)}}}
    }
}
@Composable fun OperationsPage(txs:List<Tx>,onAdd:()->Unit,onDelete:(Long)->Unit){
    Column(Modifier.fillMaxSize()){PageTitle("Opérations","Revenus et dépenses du mois sélectionné");Button(onClick=onAdd,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=GOLD,contentColor=BG)){Icon(Icons.Default.Add,null);Text("Nouvelle opération")};LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(vertical=12.dp)){items(txs){t->PanelCard{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(t.title,fontWeight=FontWeight.SemiBold);Text("${t.category} • ${t.date}",color=MUTED,fontSize=11.sp)};Text((if(t.type=="Dépense")"-" else "+")+fmt(t.amount),color=if(t.type=="Dépense")RED else GREEN);IconButton(onClick={onDelete(t.id)}){Icon(Icons.Default.Delete,null,tint=RED)}}}}}}
}
@Composable fun BudgetsPage(salary:String,onSalary:(String)->Unit,cats:List<Cat>,onBudget:(Int,Double)->Unit,txs:List<Tx>){
    LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp),contentPadding=PaddingValues(bottom=16.dp)){item{PageTitle("Budgets","Fixe une limite pour chaque catégorie")};item{OutlinedTextField(salary,onSalary,modifier=Modifier.fillMaxWidth(),label={Text("Salaire net (DA)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))};items(cats.size){i->val c=cats[i];PanelCard{Text(c.name,fontWeight=FontWeight.SemiBold);OutlinedTextField(c.limit.toLong().toString(),{onBudget(i,it.toDoubleOrNull()?:0.0)},modifier=Modifier.fillMaxWidth(),label={Text("Budget prévu (DA)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));Text("Dépensé : ${fmt(txs.filter{it.category==c.name&&it.type=="Dépense"}.sumOf{it.amount})}",color=MUTED,fontSize=11.sp)}}}
}
@Composable fun GoalsPage(goals:List<Goal>,onAdd:()->Unit,onSaved:(Int,Double)->Unit){
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)){item{PageTitle("Objectifs d'épargne","Prépare tes projets pas à pas")};item{Button(onClick=onAdd,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=GOLD,contentColor=BG)){Icon(Icons.Default.Add,null);Text("Créer un objectif")}};items(goals.size){i->val g=goals[i];PanelCard{Text(g.name,fontWeight=FontWeight.Bold);Text("Objectif : ${fmt(g.target)}");Text("Épargné : ${fmt(g.saved)}",color=GREEN);LinearProgressIndicator(progress={(g.saved/g.target).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=GREEN,trackColor=PANEL2);var value by remember(g.saved){mutableStateOf(g.saved.toLong().toString())};OutlinedTextField(value,{value=it},label={Text("Montant épargné total (DA)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));Button(onClick={onSaved(i,value.toDoubleOrNull()?:g.saved)},colors=ButtonDefaults.buttonColors(containerColor=GOLD,contentColor=BG)){Text("Mettre à jour")}}}}
}
@Composable fun MorePage(bills:()->Unit,reports:()->Unit,settings:()->Unit,history:()->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){PageTitle("Plus de rubriques","Outils complémentaires de gestion");listOf("Factures récurrentes" to bills,"Rapports mensuels" to reports,"Historique complet" to history,"Paramètres" to settings).forEach{(name,action)->PanelCard{Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(name,Modifier.weight(1f),fontWeight=FontWeight.SemiBold);IconButton(onClick=action){Icon(Icons.Default.ChevronRight,null,tint=GOLD)}}}}}
}
@Composable fun BillsPage(bills:List<Bill>,onAdd:()->Unit,onToggle:(Int)->Unit){
    Column(Modifier.fillMaxSize()){PageTitle("Factures récurrentes","Suis tes paiements mensuels");Button(onClick=onAdd,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=GOLD,contentColor=BG)){Icon(Icons.Default.Add,null);Text("Ajouter une facture")};LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(vertical=12.dp)){items(bills.size){i->val b=bills[i];PanelCard{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(b.name,fontWeight=FontWeight.SemiBold);Text("${fmt(b.amount)} • Échéance le ${b.dueDay}",color=MUTED,fontSize=11.sp)};FilterChip(b.paid,{onToggle(i)},label={Text(if(b.paid)"Payée" else "À payer")})}}}}}
}
@Composable fun ReportsPage(month:String,income:Double,spent:Double,txs:List<Tx>,cats:List<Cat>){
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)){item{PageTitle("Rapports","Résumé financier : $month")};item{PanelCard{Text("Revenus",color=MUTED);Text(fmt(income),color=GREEN,fontSize=22.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(8.dp));Text("Dépenses",color=MUTED);Text(fmt(spent),color=RED,fontSize=22.sp,fontWeight=FontWeight.Bold);HorizontalDivider(color=PANEL2,modifier=Modifier.padding(vertical=8.dp));Text("Solde net : ${fmt(income-spent)}",color=GOLD,fontWeight=FontWeight.Bold)}};item{Text("Dépenses par catégorie",fontWeight=FontWeight.Bold,fontSize=17.sp)};items(cats){c->val n=txs.filter{it.category==c.name&&it.type=="Dépense"}.sumOf{it.amount};if(n>0)PanelCard{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(c.name);Text(fmt(n),color=GOLD)};LinearProgressIndicator(progress={if(spent>0)(n/spent).toFloat() else 0f},modifier=Modifier.fillMaxWidth(),color=GOLD,trackColor=PANEL2)}}}
}
@Composable fun HistoryPage(txs:List<Tx>){
    LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){item{PageTitle("Historique complet","Toutes les opérations sauvegardées")};items(txs){t->PanelCard{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column{Text(t.title,fontWeight=FontWeight.SemiBold);Text("${t.date} • ${t.category}",color=MUTED,fontSize=10.sp)};Text((if(t.type=="Dépense")"-" else "+")+fmt(t.amount),color=if(t.type=="Dépense")RED else GREEN)}}}}
}
@Composable fun SettingsPage(pinEnabled:Boolean,onPin:()->Unit,onReset:()->Unit,onMonth:()->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){PageTitle("Paramètres","Personnalise ton application");PanelCard{Text("Protection par code PIN",fontWeight=FontWeight.SemiBold);Text(if(pinEnabled)"Un code PIN est configuré" else "Aucun code PIN configuré",color=MUTED,fontSize=11.sp);Button(onClick=onPin,colors=ButtonDefaults.buttonColors(containerColor=GOLD,contentColor=BG)){Text("Configurer / modifier le PIN")}};PanelCard{Text("Données locales",fontWeight=FontWeight.SemiBold);Text("Les données sont conservées sur cet appareil, sans compte ni connexion Internet.",color=MUTED,fontSize=12.sp)};PanelCard{Text("Réinitialisation",fontWeight=FontWeight.SemiBold);Text("Supprime les données de démonstration et recommence.",color=MUTED,fontSize=11.sp);Button(onClick=onReset,colors=ButtonDefaults.buttonColors(containerColor=RED,contentColor=BG)){Text("Réinitialiser les données")}}}
}
