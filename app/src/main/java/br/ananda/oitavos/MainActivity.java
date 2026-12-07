package br.ananda.oitavos;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Oitavos: calculadora de páginas de roteiro em oitavos.
 * Os valores são guardados em oitavos (1 página = 8 oitavos).
 * + e − somam/subtraem; × e ÷ usam o segundo valor como quantidade (3 = três vezes).
 */
public class MainActivity extends Activity {
    static final int FUNDO = 0xFFF4F5F2, TINTA = 0xFF16181D, CINZA = 0xFF555A66, LINHA = 0xFFE1E3E8,
            AZUL = 0xFF2F54EB, AZUL_ESC = 0xFF1D3BC2, AZUL_CLARO = 0xFFDDE4FF, CINZA_TECLA = 0xFFE7E9EE,
            VISOR_TXT2 = 0xFFC9CCD4, RES = 0xFF9DB1FF, VERMELHO = 0xFFB3261E;

    // ---------- estado ----------
    final List<Object> tokens = new ArrayList<>(); // Integer (oitavos) ou String (operador)
    String pag = "";
    int oit = 0;
    boolean novo = false, erro = false;
    String historico = "";

    TextView tvExpr, tvVisor, tvRotRes, tvRes, tvDetalhe;
    final Button[] chips = new Button[7];

    // ---------- lógica ----------

    static String fmt(long o) {
        boolean neg = o < 0;
        o = Math.abs(o);
        long p = o / 8, r = o % 8;
        String s;
        if (p > 0 && r > 0) s = p + " " + r + "/8";
        else if (r > 0) s = r + "/8";
        else s = String.valueOf(p);
        return (neg ? "−" : "") + s;
    }

    Integer atual() {
        if (pag.isEmpty() && oit == 0) return null;
        int p = pag.isEmpty() ? 0 : Integer.parseInt(pag);
        return p * 8 + oit;
    }

    /** Resultado em oitavos (pode ter fração), ou null se houver divisão por zero. */
    static Double calcular(List<Object> entrada) {
        List<Object> t = new ArrayList<>(entrada);
        if (!t.isEmpty() && t.get(t.size() - 1) instanceof String) t.remove(t.size() - 1);
        if (t.isEmpty()) return 0.0;
        List<Object> a = new ArrayList<>();
        a.add(((Integer) t.get(0)).doubleValue());
        for (int i = 1; i + 1 < t.size(); i += 2) {
            String op = (String) t.get(i);
            double b = ((Integer) t.get(i + 1)).doubleValue();
            int last = a.size() - 1;
            if (op.equals("×")) {
                a.set(last, (Double) a.get(last) * (b / 8.0));
            } else if (op.equals("÷")) {
                if (b == 0) return null;
                a.set(last, (Double) a.get(last) / (b / 8.0));
            } else {
                a.add(op);
                a.add(b);
            }
        }
        double v = (Double) a.get(0);
        for (int j = 1; j + 1 < a.size(); j += 2) {
            double b = (Double) a.get(j + 1);
            v = a.get(j).equals("+") ? v + b : v - b;
        }
        return v;
    }

    String textoTokens(List<Object> t) {
        StringBuilder sb = new StringBuilder();
        for (Object x : t) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(x instanceof String ? (String) x : fmt((Integer) x));
        }
        return sb.toString();
    }

    void limparTudo() {
        tokens.clear();
        pag = "";
        oit = 0;
        novo = false;
        erro = false;
        historico = "";
    }

    void digito(String k) {
        if (novo || erro) {
            limparTudo();
            pag = k;
            return;
        }
        if (pag.length() >= 3) return;
        pag = pag.equals("0") ? k : pag + k;
    }

    void oitavo(int n) {
        if (novo || erro) {
            limparTudo();
            oit = n;
            return;
        }
        oit = (oit == n) ? 0 : n;
    }

    void operador(String op) {
        if (erro) return;
        Integer c = atual();
        if (c == null) {
            if (tokens.isEmpty()) tokens.add(0);
            if (tokens.get(tokens.size() - 1) instanceof String) tokens.set(tokens.size() - 1, op);
            else tokens.add(op);
        } else {
            tokens.add(c);
            tokens.add(op);
        }
        pag = "";
        oit = 0;
        novo = false;
        historico = "";
    }

    void igual() {
        Integer c = atual();
        List<Object> t = new ArrayList<>(tokens);
        if (c != null) t.add(c);
        if (!t.isEmpty() && t.get(t.size() - 1) instanceof String) t.remove(t.size() - 1);
        if (t.size() < 3) return;
        Double r = calcular(t);
        String hist = textoTokens(t) + " =";
        tokens.clear();
        if (r == null) {
            pag = "";
            oit = 0;
            novo = true;
            erro = true;
            historico = hist;
            return;
        }
        long o = Math.round(r);
        long ab = Math.abs(o);
        if (o < 0) {
            tokens.add(0);
            tokens.add("−");
        }
        pag = String.valueOf(ab / 8);
        oit = (int) (ab % 8);
        novo = true;
        erro = false;
        historico = hist;
    }

    void apagar() {
        if (novo || erro) return;
        if (oit != 0) oit = 0;
        else if (!pag.isEmpty()) pag = pag.substring(0, pag.length() - 1);
        else if (!tokens.isEmpty()) tokens.remove(tokens.size() - 1);
    }

    // ---------- tela ----------

    void atualizar() {
        Integer c = atual();
        List<Object> t = new ArrayList<>(tokens);
        if (c != null) t.add(c);
        Double r = calcular(t);

        tvExpr.setText(novo ? historico : textoTokens(tokens));
        String visor;
        if (erro) visor = "Erro";
        else if (c != null) visor = fmt(c);
        else visor = "0";
        tvVisor.setText(visor);

        tvRotRes.setText(novo ? "Resultado" : "Resultado parcial");
        if (erro || r == null) {
            tvRes.setText("Erro");
            tvDetalhe.setText("Não dá para dividir por zero");
        } else {
            long o = Math.round(r);
            boolean exato = Math.abs(r - o) < 1e-9;
            tvRes.setText((exato ? "" : "≈ ") + fmt(o));
            tvDetalhe.setText(exato ? Math.abs(o) + " oitavos" : "Arredondado para o oitavo mais próximo");
        }

        for (int i = 0; i < 7; i++) {
            boolean on = !novo && oit == i + 1;
            chips[i].setBackground(caixa(on ? AZUL : Color.WHITE, on ? AZUL : LINHA, 12));
            chips[i].setTextColor(on ? Color.WHITE : TINTA);
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(FUNDO);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout root = vbox();
        root.setBackgroundColor(FUNDO);
        root.setPadding(dp(16), dp(16), dp(16), dp(16));

        // cabeçalho
        LinearLayout cab = hbox();
        cab.setGravity(Gravity.BOTTOM);
        TextView titulo = tv(28, TINTA, true);
        titulo.setText("Oitavos");
        TextView sub = tv(13, CINZA, false);
        sub.setText("Calculadora de páginas");
        sub.setGravity(Gravity.END);
        cab.addView(titulo, new LinearLayout.LayoutParams(0, -2, 1));
        cab.addView(sub, new LinearLayout.LayoutParams(-2, -2));
        root.addView(cab);

        // visor
        LinearLayout visor = vbox();
        visor.setBackground(caixa(TINTA, TINTA, 22));
        visor.setGravity(Gravity.BOTTOM | Gravity.END);
        visor.setPadding(dp(20), dp(16), dp(20), dp(14));
        tvExpr = mono(20, VISOR_TXT2, false);
        tvExpr.setGravity(Gravity.END);
        tvVisor = mono(64, Color.WHITE, true);
        tvVisor.setGravity(Gravity.END);
        tvVisor.setMaxLines(1);
        tvVisor.setAutoSizeTextTypeUniformWithConfiguration(28, 64, 2, TypedValue.COMPLEX_UNIT_SP);
        visor.addView(tvExpr, new LinearLayout.LayoutParams(-1, -2));
        visor.addView(tvVisor, new LinearLayout.LayoutParams(-1, dp(76)));
        View div = new View(this);
        div.setBackgroundColor(0xFF33363F);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, dp(1));
        dl.setMargins(0, dp(8), 0, dp(8));
        visor.addView(div, dl);
        LinearLayout lr = hbox();
        lr.setGravity(Gravity.CENTER_VERTICAL);
        tvRotRes = tv(13, VISOR_TXT2, false);
        tvRes = mono(22, RES, true);
        tvRes.setGravity(Gravity.END);
        lr.addView(tvRotRes, new LinearLayout.LayoutParams(-2, -2));
        lr.addView(tvRes, new LinearLayout.LayoutParams(0, -2, 1));
        visor.addView(lr, new LinearLayout.LayoutParams(-1, -2));
        tvDetalhe = tv(13, VISOR_TXT2, false);
        tvDetalhe.setGravity(Gravity.END);
        visor.addView(tvDetalhe, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(-1, -2);
        vl.setMargins(0, dp(12), 0, dp(12));
        visor.setMinimumHeight(dp(220));
        root.addView(visor, vl);

        // oitavos
        LinearLayout lc = hbox();
        for (int i = 0; i < 7; i++) {
            final int n = i + 1;
            Button c = botao(n + "/8", 16, TINTA, Color.WHITE, LINHA, 12);
            c.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            c.setContentDescription(n + " oitavos");
            c.setOnClickListener(v -> {
                toque(v);
                oitavo(n);
                atualizar();
            });
            chips[i] = c;
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, dp(50), 1);
            cp.setMargins(dp(2), 0, dp(2), 0);
            lc.addView(c, cp);
        }
        root.addView(lc);

        // teclado
        LinearLayout tec = vbox();
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, 0, 1);
        tl.setMargins(0, dp(10), 0, 0);
        root.addView(tec, tl);
        String[][] linhas = {
                {"C", "⌫", "÷", "×"},
                {"7", "8", "9", "−"},
                {"4", "5", "6", "+"},
                {"1", "2", "3", "="},
                {"0"}
        };
        for (String[] linha : linhas) {
            LinearLayout row = hbox();
            for (String k : linha) row.addView(tecla(k), lpTecla());
            tec.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
        }

        setContentView(root);
        atualizar();
    }

    Button tecla(final String k) {
        Button b;
        switch (k) {
            case "C":
                b = botao("C", 22, VERMELHO, CINZA_TECLA, CINZA_TECLA, 16);
                b.setContentDescription("Limpar tudo");
                b.setOnClickListener(v -> { toque(v); limparTudo(); atualizar(); });
                break;
            case "⌫":
                b = botao("⌫", 22, TINTA, CINZA_TECLA, CINZA_TECLA, 16);
                b.setContentDescription("Apagar");
                b.setOnClickListener(v -> { toque(v); apagar(); atualizar(); });
                break;
            case "÷":
            case "×":
            case "−":
            case "+":
                b = botao(k, 28, AZUL_ESC, AZUL_CLARO, AZUL_CLARO, 16);
                b.setOnClickListener(v -> { toque(v); operador(k); atualizar(); });
                break;
            case "=":
                b = botao("=", 30, Color.WHITE, AZUL, AZUL, 16);
                b.setContentDescription("Igual");
                b.setOnClickListener(v -> { toque(v); igual(); atualizar(); });
                break;
            default:
                b = botao(k, 26, TINTA, Color.WHITE, LINHA, 16);
                b.setContentDescription(k + " páginas");
                b.setOnClickListener(v -> { toque(v); digito(k); atualizar(); });
        }
        return b;
    }

    // ---------- ajudantes ----------

    void toque(View v) {
        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
    }

    int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    LinearLayout vbox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout hbox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    TextView tv(float sp, int cor, boolean negrito) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(cor);
        if (negrito) t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        return t;
    }

    TextView mono(float sp, int cor, boolean negrito) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(cor);
        t.setTypeface(Typeface.create(Typeface.MONOSPACE, negrito ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    GradientDrawable caixa(int fundo, int borda, int raioDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fundo);
        g.setCornerRadius(dp(raioDp));
        g.setStroke(dp(1), borda);
        return g;
    }

    Button botao(String texto, float sp, int cor, int fundo, int borda, int raioDp) {
        Button b = new Button(this);
        b.setText(texto);
        b.setAllCaps(false);
        b.setTextSize(sp);
        b.setTextColor(cor);
        b.setBackground(caixa(fundo, borda, raioDp));
        b.setStateListAnimator(null);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(0, 0, 0, 0);
        return b;
    }

    LinearLayout.LayoutParams lpTecla() {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, -1, 1);
        l.setMargins(dp(4), dp(4), dp(4), dp(4));
        return l;
    }
}
