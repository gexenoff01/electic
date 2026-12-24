package ru.homeelectrician.app;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import java.util.*;

public class MainActivity extends AppCompatActivity {
    private final int bg = 0xFF10151D, panel = 0xFF1B2430, mint = 0xFF62D6A5, white = 0xFFF2F5F7, muted = 0xFF9EABB9;
    private LinearLayout root, content;
    private EditText search;
    private TextView scanResult;
    private String aiResult="", ocrResult="";
    private TextRecognizer recognizer;
    private ImageLabeler imageLabeler;
    private Bitmap lastPhoto;
    private final List<Article> articles = new ArrayList<>();
    private ActivityResultLauncher<Void> camera;
    private ActivityResultLauncher<String> gallery;

    static class Article {
        String title, category, body;
        Article(String t, String c, String b) { title=t; category=c; body=b; }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        imageLabeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);
        seed();
        camera = registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> { if (bitmap != null) { lastPhoto=bitmap; InputImage image=InputImage.fromBitmap(bitmap, 0); runOcr(image); runAiVision(image); } });
        gallery = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> { if (uri != null) try { InputImage image=InputImage.fromFilePath(this, uri); runOcr(image); runAiVision(image); } catch(Exception e) { showScan("Не удалось открыть изображение. Попробуй другое фото."); } });
        buildUi();
    }

    private void seed() {
        articles.add(new Article("Розетка с заземлением", "Розетки", "В типовой розетке есть рабочие контакты L и N и защитный контакт PE. Фактическое назначение жил проверяют измерительным прибором, а не по цвету."));
        articles.add(new Article("Розетка без заземления", "Розетки", "Двухконтактная розетка не имеет защитного контакта PE. Не подключай защитный проводник к рабочему нулю."));
        articles.add(new Article("Одноклавишный выключатель", "Выключатели", "Обычно коммутирует фазный провод световой цепи. Схема конкретного изделия и маркировка клемм имеют приоритет."));
        articles.add(new Article("Двухклавишный выключатель", "Выключатели", "Управляет двумя группами освещения. Назначение общей и выходных клемм сверяй с маркировкой производителя."));
        articles.add(new Article("Проходной выключатель", "Выключатели", "Используется для управления одним светом из двух мест. Требует двух проходных переключателей и соответствующей схемы."));
        articles.add(new Article("Светильник", "Освещение", "Перед обслуживанием отключают соответствующую цепь и проверяют отсутствие напряжения. Корпус светильника класса I требует PE."));
        articles.add(new Article("Лампы E27 и E14", "Освещение", "E27 и E14 — типы резьбового цоколя. Перед заменой выключи питание и дождись остывания лампы."));
        articles.add(new Article("Распределительная коробка", "Соединения", "Внутри находятся соединения проводников. Соединители выбирают по материалу, сечению и типу жил; скрутка без подходящего соединения ненадёжна."));
        articles.add(new Article("Клеммники", "Соединения", "Проверь допустимые материал, сечение, ток и длину зачистки по паспорту клеммы. Не смешивай медь и алюминий без предназначенного для этого соединителя."));
        articles.add(new Article("Автоматический выключатель", "Защита", "Маркировка вроде B16 или C16 обычно указывает характеристику и номинальный ток. Подбор защиты выполняют по кабелю и расчёту, а не только по нагрузке."));
        articles.add(new Article("УЗО", "Защита", "УЗО реагирует на дифференциальный ток и само по себе не защищает от перегрузки и короткого замыкания. Нужна согласованная защита автоматом."));
        articles.add(new Article("Дифавтомат", "Защита", "Совмещает функции автоматического выключателя и УЗО. Проверяй схему, номиналы и тип устройства по паспорту."));
        articles.add(new Article("L / N / PE", "Провода", "L — фазный проводник, N — нейтральный, PE — защитный. Цветовая маркировка — подсказка, но не доказательство назначения жилы."));
        articles.add(new Article("Маркировка проводов", "Провода", "Жёлто-зелёный обычно используют для PE, синий — для N, другие цвета — для L. Старые и ошибочно смонтированные сети могут не соответствовать цветам."));
    }

    private void buildUi() {
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(18),dp(18),dp(18),dp(12)); root.setBackgroundColor(bg);
        ScrollView scroll = new ScrollView(this); content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1,0,1)); setContentView(root);
        TextView title = text("ДОМАШНИЙ ЭЛЕКТРИК", 22, white, true); content.addView(title);
        TextView sub = text("Офлайн-справочник и ИИ-анализ фото", 13, muted, false); content.addView(sub);
        space(content,18);
        TextView scanTitle = text("ИИ РАСПОЗНАВАНИЕ ПО ФОТО",16,mint,true); content.addView(scanTitle);
        TextView hint = text("Нейросеть на телефоне анализирует изображение и пытается определить видимые объекты. Дополнительно OCR читает маркировку и ищет статью справочника. Работает офлайн; результат может ошибаться.",13,muted,false); content.addView(hint);
        LinearLayout actions = new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
        Button take = button("📷 Камера"); take.setOnClickListener(v -> camera.launch(null));
        Button pick = button("🖼 Галерея"); pick.setOnClickListener(v -> gallery.launch("image/*"));
        actions.addView(take,new LinearLayout.LayoutParams(0,dp(50),1)); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(50),1); p.leftMargin=dp(8); actions.addView(pick,p); content.addView(actions);
        scanResult = text("Результат ИИ-анализа и чтения маркировки появится здесь.",14,white,false); scanResult.setPadding(dp(14),dp(14),dp(14),dp(14)); scanResult.setBackground(round(panel,14)); LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2); rp.topMargin=dp(10); content.addView(scanResult,rp);
        space(content,22);
        content.addView(text("СПРАВОЧНИК",16,mint,true));
        search = new EditText(this); search.setSingleLine(true); search.setTextColor(white); search.setHintTextColor(muted); search.setHint("Поиск: розетка, C16, PE, выключатель…"); search.setPadding(dp(14),0,dp(14),0); search.setBackground(round(panel,12)); LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(50)); sp.topMargin=dp(10); content.addView(search,sp);
        search.addTextChangedListener(new android.text.TextWatcher(){ public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){ renderArticles(s.toString()); } public void afterTextChanged(android.text.Editable e){} });
        LinearLayout chips = new LinearLayout(this); chips.setOrientation(LinearLayout.HORIZONTAL); chips.setPadding(0,dp(10),0,dp(6)); content.addView(chips);
        for(String c:new String[]{"Все","Розетки","Выключатели","Освещение","Соединения","Защита","Провода"}) { TextView chip=text(c,12,mint,true); chip.setPadding(dp(10),dp(8),dp(10),dp(8)); chip.setBackground(round(panel,18)); LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,-2); cp.rightMargin=dp(6); chips.addView(chip,cp); chip.setOnClickListener(v->{ search.setText(c.equals("Все")?"":c); }); }
        renderArticles("");
        TextView safety=text("БЕЗОПАСНОСТЬ: ИИ, фото и OCR не определяют наличие напряжения и не подтверждают назначение жил. Перед работой отключи питание и проверь отсутствие напряжения исправным прибором. Работы в щите и у счётчика — специалисту.",12,0xFFFFC27A,false); safety.setPadding(0,dp(18),0,dp(12)); content.addView(safety);
    }

    private void renderArticles(String q) {
        if(content==null) return;
        // Remove only article cards: they are tagged with article-card.
        for(int i=content.getChildCount()-1;i>=0;i--){ View v=content.getChildAt(i); if("article-card".equals(v.getTag())) content.removeViewAt(i); }
        String term=q.trim().toLowerCase(Locale.ROOT);
        for(Article a:articles){ if(!term.isEmpty() && !(a.title+" "+a.category+" "+a.body).toLowerCase(Locale.ROOT).contains(term)) continue;
            LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(14),dp(13),dp(14),dp(13)); card.setBackground(round(panel,12)); card.setTag("article-card"); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=dp(8); content.addView(card,lp);
            card.addView(text(a.category.toUpperCase(Locale.ROOT),10,mint,true)); card.addView(text(a.title,16,white,true)); TextView body=text(a.body,13,muted,false); body.setPadding(0,dp(5),0,0); card.addView(body);
        }
    }

    // On-device neural image labeling. This is a general-purpose model, not a
    // custom electrical-equipment detector; labels are presented as hypotheses.
    private void runAiVision(InputImage image) {
        aiResult="ИИ анализирует изображение на устройстве…"; refreshScan();
        imageLabeler.process(image)
            .addOnSuccessListener(this::handleAiLabels)
            .addOnFailureListener(e -> { aiResult="Не удалось выполнить ИИ-анализ фото. Попробуй другое изображение."; refreshScan(); });
    }

    private void handleAiLabels(List<ImageLabel> labels) {
        if (labels == null || labels.isEmpty()) {
            aiResult="ИИ не смог уверенно определить объекты на фото. Попробуй снять устройство целиком, при хорошем освещении."; refreshScan();
            return;
        }
        StringBuilder out=new StringBuilder("ИИ-АНАЛИЗ ИЗОБРАЖЕНИЯ (локальная нейросеть):\n");
        LinkedHashSet<Article> suggestions=new LinkedHashSet<>();
        int shown=0;
        for(ImageLabel label:labels) {
            if(shown++>=6) break;
            out.append("• ").append(label.getText()).append(" — ").append(Math.round(label.getConfidence()*100)).append("%\n");
            String t=label.getText().toLowerCase(Locale.ROOT);
            if(t.contains("switch") || t.contains("button")) { addByTitle(suggestions,"Одноклавишный выключатель"); addByTitle(suggestions,"Автоматический выключатель"); }
            if(t.contains("lamp") || t.contains("light") || t.contains("bulb") || t.contains("lighting")) { addByTitle(suggestions,"Светильник"); addByTitle(suggestions,"Лампы E27 и E14"); }
            if(t.contains("plug") || t.contains("socket") || t.contains("outlet")) addByTitle(suggestions,"Розетка с заземлением");
            if(t.contains("wire") || t.contains("cable")) addByTitle(suggestions,"L / N / PE");
        }
        if(!suggestions.isEmpty()) {
            out.append("\nВОЗМОЖНЫЕ РАЗДЕЛЫ СПРАВОЧНИКА:\n");
            for(Article a:suggestions) out.append("• ").append(a.title).append("\n");
        } else {
            out.append("\nМодель не распознала конкретный электрический компонент. Это общая модель классификации изображений, а не специализированная модель электрики.");
        }
        out.append("\n\nУверенность модели не является подтверждением типа устройства или безопасности подключения. Проверь маркировку и паспорт.");
        aiResult=out.toString(); refreshScan();
    }

    private void runOcr(InputImage image) {
        ocrResult="Читаю маркировку на устройстве…"; refreshScan();
        recognizer.process(image).addOnSuccessListener(this::handleText).addOnFailureListener(e -> { ocrResult="Не удалось распознать текст. Сделай фото ближе, без бликов и в фокусе."; refreshScan(); });
    }
    private void handleText(Text result) {
        String raw=result.getText()==null?"":result.getText().trim();
        if(raw.isEmpty()){ ocrResult="Текст на фото не найден. Попробуй приблизить маркировку и улучшить освещение."; refreshScan(); return; }
        String normalized=raw.toUpperCase(Locale.ROOT);
        LinkedHashSet<Article> found=new LinkedHashSet<>();
        if(normalized.matches("(?s).*\\b(C|B|D)\\s?\\d{1,2}\\b.*") || normalized.contains("KA")) addByTitle(found,"Автоматический выключатель");
        if(normalized.contains("30MA") || normalized.contains("IΔN") || normalized.contains("TEST")) addByTitle(found,"УЗО");
        if(normalized.contains("E27") || normalized.contains("E14") || normalized.contains("LED")) addByTitle(found,"Лампы E27 и E14");
        if(normalized.contains("L") || normalized.contains("N") || normalized.contains("PE") || normalized.contains("GROUND")) addByTitle(found,"L / N / PE");
        if(normalized.contains("16A") || normalized.contains("10A") || normalized.contains("20A") || normalized.contains("230V") || normalized.contains("400V")) addByTitle(found,"Автоматический выключатель");
        StringBuilder out=new StringBuilder("РАСПОЗНАННЫЙ ТЕКСТ:\n").append(raw).append("\n\n");
        if(found.isEmpty()) out.append("Точное совпадение со справочником не найдено. Используй поиск ниже по распознанной надписи. Это распознавание текста, а не определение типа устройства по внешнему виду.");
        else { out.append("ВОЗМОЖНО, ПОДХОДЯТ РАЗДЕЛЫ:\n"); for(Article a:found) out.append("• ").append(a.title).append(" — ").append(a.body).append("\n\n"); out.append("Совпадение ориентировочное: проверь маркировку и паспорт изделия."); }
        ocrResult=out.toString(); refreshScan();
        if(search!=null) { String token=firstUsefulToken(raw); if(!token.isEmpty()) search.setText(token); }
    }
    private String firstUsefulToken(String s){ for(String t:s.split("\\s+")){ String x=t.replaceAll("[^A-Za-zА-Яа-я0-9Δ]",""); if(x.length()>=2) return x; } return ""; }
    private void addByTitle(Set<Article> set,String title){ for(Article a:articles) if(a.title.equals(title)) set.add(a); }
    private void showScan(String s){ if(scanResult!=null) scanResult.setText(s); }
    private void refreshScan(){ if(scanResult!=null) scanResult.setText((aiResult.isEmpty()?"":aiResult)+ (aiResult.isEmpty()||ocrResult.isEmpty()?"":"\n\n----------------\n\n") + (ocrResult.isEmpty()?"":ocrResult)); }

    private TextView text(String s,int size,int color,boolean bold){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if(bold)t.setTypeface(null,1); return t; }
    private Button button(String s){ Button b=new Button(this); b.setText(s); b.setTextColor(bg); b.setTextSize(14); b.setAllCaps(false); b.setTypeface(null,1); b.setBackground(round(mint,12)); return b; }
    private android.graphics.drawable.GradientDrawable round(int color,int radius){ android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    private void space(LinearLayout l,int h){ View v=new View(this); l.addView(v,new LinearLayout.LayoutParams(1,dp(h))); }
    private int dp(float v){ return (int)(v*getResources().getDisplayMetrics().density+0.5f); }
    @Override protected void onDestroy(){ super.onDestroy(); if(recognizer!=null) recognizer.close(); if(imageLabeler!=null) imageLabeler.close(); }
}
