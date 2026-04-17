package org.example.reporting;

import org.example.core.domain.Transaction;
import org.example.core.domain.TransactionFilter;
import org.example.core.repository.TransactionRepository;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class ReportGenerator {

    private static final DateTimeFormatter MONTH_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneId.systemDefault());

    private final TransactionRepository transactionRepository;

    public ReportGenerator(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    private static String esc(String s) {
        if (s == null) return ""; // deliberate empty-string fallback; callers should handle null explicitly
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                .replace("</script>", "<\\/script>");
    }

    /**
     * Generates the report for the given date range and writes it to outputPath.
     */
    public Path generate(Instant from, Instant to, Path outputPath) throws IOException {
        List<Transaction> transactions = transactionRepository.findByDateRange(from, to, TransactionFilter.all());
        ReportDataModel model = buildDataModel(transactions, from, to);
        Files.writeString(outputPath, buildHtml(model), StandardCharsets.UTF_8);
        return outputPath;
    }

    /**
     * Package-visible for testing.
     */
    ReportDataModel buildDataModel(List<Transaction> txns, Instant from, Instant to) {
        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;

        Map<Transaction.AccountType, BigDecimal[]> byAccountType = new LinkedHashMap<>();
        for (Transaction.AccountType at : Transaction.AccountType.values()) {
            byAccountType.put(at, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }

        Map<String, BigDecimal[]> monthlyTrend = new TreeMap<>();
        Map<String, BigDecimal> categoryBreakdownRaw = new LinkedHashMap<>();
        Map<String, BigDecimal> merchantMap = new LinkedHashMap<>();
        Map<String, BigDecimal> investmentMonthly = new TreeMap<>();
        Map<String, Map<String, BigDecimal>> categorySubBreakdown = new LinkedHashMap<>();

        for (Transaction t : txns) {
            String monthKey = MONTH_FMT.format(t.getTransactedAt());
            monthlyTrend.computeIfAbsent(monthKey, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});

            if (t.getType() == Transaction.Type.DEBIT) {
                totalDebit = totalDebit.add(t.getAmount());
                byAccountType.get(t.getAccountType())[0] =
                        byAccountType.get(t.getAccountType())[0].add(t.getAmount());
                monthlyTrend.get(monthKey)[0] = monthlyTrend.get(monthKey)[0].add(t.getAmount());

                if (t.getCategory() != null) {
                    String catName = t.getCategory().getName();
                    categoryBreakdownRaw.merge(catName, t.getAmount(), BigDecimal::add);

                    String subCat = t.getSubCategory() != null ? t.getSubCategory() : "(unspecified)";
                    categorySubBreakdown
                            .computeIfAbsent(catName, k -> new LinkedHashMap<>())
                            .merge(subCat, t.getAmount(), BigDecimal::add);

                    if ("Investments".equals(catName)) {
                        investmentMonthly.merge(monthKey, t.getAmount(), BigDecimal::add);
                    }
                }

                if (t.getMerchant() != null) {
                    merchantMap.merge(t.getMerchant(), t.getAmount(), BigDecimal::add);
                }
            } else {
                totalCredit = totalCredit.add(t.getAmount());
                byAccountType.get(t.getAccountType())[1] =
                        byAccountType.get(t.getAccountType())[1].add(t.getAmount());
                monthlyTrend.get(monthKey)[1] = monthlyTrend.get(monthKey)[1].add(t.getAmount());
            }
        }

        BigDecimal netCashflow = totalCredit.subtract(totalDebit);

        // Sort category breakdown by amount descending
        Map<String, BigDecimal> categoryBreakdown = categoryBreakdownRaw.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a, LinkedHashMap::new));

        // Top 10 merchants sorted by amount descending
        List<Map.Entry<String, BigDecimal>> topMerchants = merchantMap.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(10)
                .collect(Collectors.toList());

        // Defensive copies of mutable BigDecimal[] arrays to prevent external mutation
        Map<Transaction.AccountType, BigDecimal[]> byAccountTypeCopy = new LinkedHashMap<>();
        byAccountType.forEach((k, v) -> byAccountTypeCopy.put(k, new BigDecimal[]{v[0], v[1]}));

        Map<String, BigDecimal[]> monthlyTrendCopy = new TreeMap<>();
        monthlyTrend.forEach((k, v) -> monthlyTrendCopy.put(k, new BigDecimal[]{v[0], v[1]}));

        // Unmodifiable deep copy of categorySubBreakdown
        Map<String, Map<String, BigDecimal>> categorySubBreakdownCopy = new LinkedHashMap<>();
        categorySubBreakdown.forEach((cat, subMap) ->
                categorySubBreakdownCopy.put(cat, Collections.unmodifiableMap(new LinkedHashMap<>(subMap))));

        return new ReportDataModel(
                from,
                to,
                totalDebit,
                totalCredit,
                netCashflow,
                txns.size(),
                Collections.unmodifiableMap(byAccountTypeCopy),
                Collections.unmodifiableMap(monthlyTrendCopy),
                Collections.unmodifiableMap(categoryBreakdown),
                Collections.unmodifiableList(topMerchants),
                Collections.unmodifiableMap(investmentMonthly),
                Collections.unmodifiableList(txns),
                Collections.unmodifiableMap(categorySubBreakdownCopy)
        );
    }

    /**
     * Package-visible for testing.
     */
    String buildHtml(ReportDataModel model) throws IOException {
        String echartsJs = loadECharts();
        String reportJson = buildJson(model);

        String css = "body{font-family:sans-serif;margin:0;padding:16px;background:#f5f5f5}" +
                "#app{max-width:1200px;margin:0 auto}" +
                "#summary-header{display:flex;gap:16px;flex-wrap:wrap;margin-bottom:24px}" +
                ".card{background:#fff;border-radius:8px;padding:16px;flex:1;min-width:140px;box-shadow:0 1px 3px rgba(0,0,0,.1)}" +
                ".card .label{font-size:12px;color:#666;text-transform:uppercase}" +
                ".card .value{font-size:24px;font-weight:bold;margin-top:4px}" +
                ".account-type-row{display:flex;gap:16px;flex-wrap:wrap;flex-basis:100%;margin-top:12px}" +
                "[id$='-chart']{background:#fff;border-radius:8px;margin-bottom:24px;padding:16px;box-shadow:0 1px 3px rgba(0,0,0,.1)}" +
                "#transaction-table{background:#fff;border-radius:8px;padding:16px;box-shadow:0 1px 3px rgba(0,0,0,.1)}" +
                "table{width:100%;border-collapse:collapse}" +
                "th,td{text-align:left;padding:8px 12px;border-bottom:1px solid #eee}" +
                "th{font-weight:600;color:#333}";

        String initScript = "function fmt(n){return'\\u20B9'+Number(n).toLocaleString('en-IN',{minimumFractionDigits:2,maximumFractionDigits:2})}\n" +
                "var d=REPORT_DATA;\n" +
                "(function(){\n" +
                "  var hdr=document.getElementById('summary-header');\n" +
                "  hdr.innerHTML=\n" +
                "    '<div class=\"card\"><div class=\"label\">Total Spend</div><div class=\"value\" style=\"color:#e53e3e\">'+fmt(d.totalDebit)+'</div></div>'\n" +
                "   +'<div class=\"card\"><div class=\"label\">Total Income</div><div class=\"value\" style=\"color:#38a169\">'+fmt(d.totalCredit)+'</div></div>'\n" +
                "   +'<div class=\"card\"><div class=\"label\">Net Cashflow</div><div class=\"value\" style=\"color:'+(d.netCashflow>=0?'#38a169':'#e53e3e')+'\">'+" +
                "fmt(d.netCashflow)+'</div></div>'\n" +
                "   +'<div class=\"card\"><div class=\"label\">Transactions</div><div class=\"value\">'+d.transactionCount+'</div></div>';\n" +
                "  var atHtml=Object.keys(d.byAccountType)\n" +
                "    .filter(function(at){return d.byAccountType[at][0]>0||d.byAccountType[at][1]>0;})\n" +
                "    .map(function(at){\n" +
                "      return '<div class=\"card\"><div class=\"label\">'+at.replace(/_/g,' ')+'</div>'\n" +
                "            +'<div style=\"font-size:13px;margin-top:4px\">Spend:<b style=\"color:#e53e3e\">'+fmt(d.byAccountType[at][0])+'</b></div>'\n" +
                "            +'<div style=\"font-size:13px\">Income:<b style=\"color:#38a169\">'+fmt(d.byAccountType[at][1])+'</b></div></div>';\n" +
                "    }).join('');\n" +
                "  if(atHtml)hdr.insertAdjacentHTML('beforeend','<div class=\"account-type-row\">'+atHtml+'</div>');\n" +
                "})();\n" +
                "// Transaction table: paginated, sortable, searchable\n" +
                "(function(){\n" +
                "  var PAGE=25,pg=0,sCol=0,sAsc=true,q='';\n" +
                "  var con=document.getElementById('transaction-table');\n" +
                "  function gv(t,c){\n" +
                "    return c===0?t.transactedAt:c===1?(t.merchant||''):c===2?(t.description||''):\n" +
                "           c===3?(t.category||''):Number(t.amount)*(t.type==='DEBIT'?-1:1);\n" +
                "  }\n" +
                "  function filt(){\n" +
                "    if(!q)return d.transactions;\n" +
                "    var lq=q.toLowerCase();\n" +
                "    return d.transactions.filter(function(t){\n" +
                "      return (t.merchant||'').toLowerCase().indexOf(lq)>=0||\n" +
                "             (t.description||'').toLowerCase().indexOf(lq)>=0||\n" +
                "             (t.category||'').toLowerCase().indexOf(lq)>=0;\n" +
                "    });\n" +
                "  }\n" +
                "  function draw(){\n" +
                "    var data=filt().slice().sort(function(a,b){\n" +
                "      var av=gv(a,sCol),bv=gv(b,sCol);\n" +
                "      return av<bv?(sAsc?-1:1):av>bv?(sAsc?1:-1):0;\n" +
                "    });\n" +
                "    var tot=data.length,maxPg=Math.max(0,Math.ceil(tot/PAGE)-1);\n" +
                "    if(pg>maxPg)pg=maxPg;\n" +
                "    var slice=data.slice(pg*PAGE,(pg+1)*PAGE);\n" +
                "    var cols=['Date','Merchant','Description','Category','Amount'];\n" +
                "    var hdr=cols.map(function(c,i){\n" +
                "      var arr=sCol===i?(sAsc?' \\u2191':' \\u2193'):'';\n" +
                "      return '<th data-col=\"'+i+'\" style=\"cursor:pointer'+(i===4?';text-align:right':'')+'\">'+(c+arr)+'</th>';\n" +
                "    }).join('');\n" +
                "    var body=slice.map(function(t){\n" +
                "      return '<tr><td>'+t.transactedAt.substring(0,10)+'</td>'\n" +
                "            +'<td>'+(t.merchant||'\\u2014')+'</td>'\n" +
                "            +'<td>'+(t.description||'\\u2014')+'</td>'\n" +
                "            +'<td>'+(t.category||'\\u2014')+'</td>'\n" +
                "            +'<td style=\"text-align:right;color:'+(t.type==='DEBIT'?'#e53e3e':'#38a169')+'\">'+fmt(t.amount)+'</td></tr>';\n" +
                "    }).join('');\n" +
                "    var s=tot===0?0:pg*PAGE+1,e=Math.min((pg+1)*PAGE,tot);\n" +
                "    con.innerHTML='<h3>Transactions</h3>'\n" +
                "      +'<input id=\"tx-search\" type=\"text\" placeholder=\"Search\\u2026\" style=\"width:100%;box-sizing:border-box;padding:8px;margin-bottom:12px;border:1px solid #ddd;border-radius:4px\">'\n" +
                "      +'<table><thead><tr>'+hdr+'</tr></thead><tbody>'+body+'</tbody></table>'\n" +
                "      +'<div style=\"display:flex;align-items:center;gap:12px;margin-top:12px\">'\n" +
                "      +'<button id=\"tx-prev\"'+(pg===0?' disabled':'')+'>&#8592; Prev</button>'\n" +
                "      +'<span>'+(tot===0?'0 results':s+'\\u2013'+e+' of '+tot)+'</span>'\n" +
                "      +'<button id=\"tx-next\"'+(pg>=maxPg?' disabled':'')+'>Next &#8594;</button>'\n" +
                "      +'</div>';\n" +
                "    document.getElementById('tx-search').value=q;\n" +
                "    document.getElementById('tx-search').oninput=function(){q=this.value;pg=0;draw();};\n" +
                "    document.getElementById('tx-prev').onclick=function(){if(pg>0){pg--;draw();}};\n" +
                "    document.getElementById('tx-next').onclick=function(){if(pg<maxPg){pg++;draw();}};\n" +
                "    con.querySelector('thead').onclick=function(e){\n" +
                "      var el=e.target;while(el&&!el.getAttribute('data-col'))el=el.parentNode;\n" +
                "      if(!el)return;\n" +
                "      var c=parseInt(el.getAttribute('data-col'));\n" +
                "      sCol===c?sAsc=!sAsc:(sCol=c,sAsc=true);pg=0;draw();\n" +
                "    };\n" +
                "  }\n" +
                "  draw();\n" +
                "})();\n" +
                "\n" +
                "// Monthly trend chart\n" +
                "(function(){\n" +
                "  var months=Object.keys(d.monthlyTrend).sort();\n" +
                "  var debits=months.map(function(m){return d.monthlyTrend[m][0];});\n" +
                "  var credits=months.map(function(m){return d.monthlyTrend[m][1];});\n" +
                "  var chart=echarts.init(document.getElementById('trend-chart'));\n" +
                "  chart.setOption({title:{text:'Monthly Trend'},tooltip:{trigger:'axis'},legend:{data:['Debit','Credit']},\n" +
                "    xAxis:{type:'category',data:months},yAxis:{type:'value'},\n" +
                "    series:[{name:'Debit',type:'bar',data:debits,itemStyle:{color:'#e53e3e'}},{name:'Credit',type:'bar',data:credits,itemStyle:{color:'#38a169'}}]});\n" +
                "})();\n" +
                "\n" +
                "// Category breakdown chart (donut + subcategory stacked bar drill-down)\n" +
                "(function(){\n" +
                "  var cats=Object.keys(d.categoryBreakdown);\n" +
                "  var pieData=cats.map(function(c){return{name:c,value:d.categoryBreakdown[c]};});\n" +
                "  var donut=echarts.init(document.getElementById('category-donut-chart'));\n" +
                "  donut.setOption({title:{text:'Category Breakdown'},tooltip:{trigger:'item',formatter:function(p){return p.name+': '+fmt(p.value)+' ('+p.percent+'%)'}},\n" +
                "    series:[{type:'pie',radius:['40%','70%'],data:pieData,emphasis:{itemStyle:{shadowBlur:10}}}]});\n" +
                "  var bar=echarts.init(document.getElementById('category-sub-chart'));\n" +
                "  function showSub(catName){\n" +
                "    var sub=d.categorySubBreakdown[catName]||{};\n" +
                "    var subKeys=Object.keys(sub);\n" +
                "    bar.setOption({title:{text:catName+' — Subcategory Breakdown'},tooltip:{trigger:'axis'},\n" +
                "      xAxis:{type:'category',data:subKeys},yAxis:{type:'value'},\n" +
                "      series:[{type:'bar',data:subKeys.map(function(k){return sub[k];}),itemStyle:{color:'#805ad5'}}]},true);\n" +
                "  }\n" +
                "  if(cats.length>0)showSub(cats[0]);\n" +
                "  donut.on('click',function(p){showSub(p.name);});\n" +
                "})();\n" +
                "\n" +
                "// Account-wise spend split pie chart\n" +
                "(function(){\n" +
                "  var ats=Object.keys(d.byAccountType);\n" +
                "  var pieData=ats\n" +
                "    .filter(function(a){return d.byAccountType[a][0]>0;})\n" +
                "    .map(function(a){return{name:a.replace(/_/g,' '),value:d.byAccountType[a][0]};});\n" +
                "  var chart=echarts.init(document.getElementById('account-chart'));\n" +
                "  chart.setOption({title:{text:'Spend by Account Type'},tooltip:{trigger:'item',formatter:function(p){return p.name+': '+fmt(p.value)+' ('+p.percent+'%)';}},\n" +
                "    series:[{type:'pie',radius:'60%',data:pieData}]});\n" +
                "})();\n" +
                "\n" +
                "// Top merchants chart\n" +
                "(function(){\n" +
                "  var names=d.topMerchants.map(function(m){return m.name;});\n" +
                "  var amounts=d.topMerchants.map(function(m){return m.amount;});\n" +
                "  var chart=echarts.init(document.getElementById('merchant-chart'));\n" +
                "  chart.setOption({title:{text:'Top Merchants'},tooltip:{trigger:'axis'},\n" +
                "    xAxis:{type:'value'},yAxis:{type:'category',data:names.slice().reverse()},\n" +
                "    series:[{type:'bar',data:amounts.slice().reverse(),itemStyle:{color:'#4299e1'}}]});\n" +
                "})();\n" +
                "\n" +
                "// Investment tracking chart: monthly bar + cumulative line\n" +
                "(function(){\n" +
                "  var months=Object.keys(d.investmentMonthly).sort();\n" +
                "  var monthly=months.map(function(m){return d.investmentMonthly[m];});\n" +
                "  var cumulative=[];var sum=0;\n" +
                "  monthly.forEach(function(v){sum+=Number(v);cumulative.push(sum);});\n" +
                "  var chart=echarts.init(document.getElementById('investment-chart'));\n" +
                "  chart.setOption({title:{text:'Investment Tracking'},tooltip:{trigger:'axis'},legend:{data:['Monthly','Cumulative']},\n" +
                "    xAxis:{type:'category',data:months},\n" +
                "    yAxis:[{type:'value',name:'Monthly'},{type:'value',name:'Cumulative'}],\n" +
                "    series:[{name:'Monthly',type:'bar',data:monthly,itemStyle:{color:'#805ad5'}},\n" +
                "            {name:'Cumulative',type:'line',yAxisIndex:1,data:cumulative,itemStyle:{color:'#ed8936'},smooth:true}]});\n" +
                "})();";

        return "<!DOCTYPE html>\n" +
                "<html lang=\"en\">\n" +
                "<head>\n" +
                "  <meta charset=\"UTF-8\">\n" +
                "  <meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">\n" +
                "  <title>Expense Report</title>\n" +
                "  <style>" + css + "</style>\n" +
                "</head>\n" +
                "<body>\n" +
                "<div id=\"app\">\n" +
                "  <div id=\"summary-header\"></div>\n" +
                "  <div id=\"trend-chart\" style=\"height:400px\"></div>\n" +
                "  <div id=\"category-donut-chart\" style=\"height:400px\"></div>\n" +
                "  <div id=\"category-sub-chart\" style=\"height:300px\"></div>\n" +
                "  <div id=\"account-chart\" style=\"height:400px\"></div>\n" +
                "  <div id=\"merchant-chart\" style=\"height:400px\"></div>\n" +
                "  <div id=\"investment-chart\" style=\"height:400px\"></div>\n" +
                "  <div id=\"transaction-table\"></div>\n" +
                "</div>\n" +
                "<script>" + echartsJs + "</script>\n" +
                "<script>const REPORT_DATA=" + reportJson + ";</script>\n" +
                "<script>" + initScript + "</script>\n" +
                "</body>\n" +
                "</html>";
    }

    private String loadECharts() throws IOException {
        try (var is = getClass().getResourceAsStream("/echarts.min.js")) {
            if (is == null) throw new IllegalStateException("echarts.min.js not found in classpath");
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String buildJson(ReportDataModel model) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"totalDebit\":").append(model.totalDebit()).append(",");
        sb.append("\"totalCredit\":").append(model.totalCredit()).append(",");
        sb.append("\"netCashflow\":").append(model.netCashflow()).append(",");
        sb.append("\"transactionCount\":").append(model.transactionCount()).append(",");

        // byAccountType
        sb.append("\"byAccountType\":{");
        boolean firstAt = true;
        for (Map.Entry<Transaction.AccountType, BigDecimal[]> entry : model.byAccountType().entrySet()) {
            if (!firstAt) sb.append(",");
            firstAt = false;
            sb.append("\"").append(entry.getKey().name()).append("\":[");
            sb.append(entry.getValue()[0]).append(",").append(entry.getValue()[1]).append("]");
        }
        sb.append("},");

        // monthlyTrend
        sb.append("\"monthlyTrend\":{");
        boolean firstMt = true;
        for (Map.Entry<String, BigDecimal[]> entry : model.monthlyTrend().entrySet()) {
            if (!firstMt) sb.append(",");
            firstMt = false;
            sb.append("\"").append(esc(entry.getKey())).append("\":[");
            sb.append(entry.getValue()[0]).append(",").append(entry.getValue()[1]).append("]");
        }
        sb.append("},");

        // categoryBreakdown
        sb.append("\"categoryBreakdown\":{");
        boolean firstCb = true;
        for (Map.Entry<String, BigDecimal> entry : model.categoryBreakdown().entrySet()) {
            if (!firstCb) sb.append(",");
            firstCb = false;
            sb.append("\"").append(esc(entry.getKey())).append("\":").append(entry.getValue());
        }
        sb.append("},");

        // topMerchants
        sb.append("\"topMerchants\":[");
        boolean firstTm = true;
        for (Map.Entry<String, BigDecimal> entry : model.topMerchants()) {
            if (!firstTm) sb.append(",");
            firstTm = false;
            sb.append("{\"name\":\"").append(esc(entry.getKey())).append("\",\"amount\":").append(entry.getValue()).append("}");
        }
        sb.append("],");

        // investmentMonthly
        sb.append("\"investmentMonthly\":{");
        boolean firstIm = true;
        for (Map.Entry<String, BigDecimal> entry : model.investmentMonthly().entrySet()) {
            if (!firstIm) sb.append(",");
            firstIm = false;
            sb.append("\"").append(esc(entry.getKey())).append("\":").append(entry.getValue());
        }
        sb.append("},");

        // categorySubBreakdown
        sb.append("\"categorySubBreakdown\":{");
        boolean firstCsb = true;
        for (Map.Entry<String, Map<String, BigDecimal>> catEntry : model.categorySubBreakdown().entrySet()) {
            if (!firstCsb) sb.append(",");
            firstCsb = false;
            sb.append("\"").append(esc(catEntry.getKey())).append("\":{");
            boolean firstSub = true;
            for (Map.Entry<String, BigDecimal> subEntry : catEntry.getValue().entrySet()) {
                if (!firstSub) sb.append(",");
                firstSub = false;
                sb.append("\"").append(esc(subEntry.getKey())).append("\":").append(subEntry.getValue());
            }
            sb.append("}");
        }
        sb.append("},");

        // transactions
        sb.append("\"transactions\":[");
        boolean firstTx = true;
        for (Transaction t : model.transactions()) {
            if (!firstTx) sb.append(",");
            firstTx = false;
            sb.append("{");
            sb.append("\"id\":\"").append(t.getId()).append("\",");
            sb.append("\"amount\":").append(t.getAmount()).append(",");
            sb.append("\"type\":\"").append(t.getType().name()).append("\",");
            sb.append("\"accountType\":\"").append(t.getAccountType().name()).append("\",");
            if (t.getMerchant() != null) {
                sb.append("\"merchant\":\"").append(esc(t.getMerchant())).append("\",");
            } else {
                sb.append("\"merchant\":null,");
            }
            sb.append("\"description\":").append(t.getDescription() == null ? "null" : "\"" + esc(t.getDescription()) + "\"").append(",");
            sb.append("\"transactedAt\":\"").append(t.getTransactedAt().toString()).append("\",");
            if (t.getCategory() != null) {
                sb.append("\"category\":\"").append(esc(t.getCategory().getName())).append("\",");
            } else {
                sb.append("\"category\":null,");
            }
            if (t.getSubCategory() != null) {
                sb.append("\"subCategory\":\"").append(esc(t.getSubCategory())).append("\"");
            } else {
                sb.append("\"subCategory\":null");
            }
            sb.append("}");
        }
        sb.append("]");

        sb.append("}");
        return sb.toString();
    }
}
