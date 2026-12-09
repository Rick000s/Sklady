package com.example.sklady.gui;

import com.example.sklady.enums.eTypProhl;
import com.example.sklady.enums.enumPriorita;
import com.example.sklady.managers.AgendaSklady;
import com.example.sklady.models.Produkt;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class HaldaOkno {

    private static final double ROZESTUP_X = 52;
    private static final double ROZESTUP_Y = 70;
    private static final double POLOMER = 23;

    private static final Color BARVA_UZEL = Color.web("#F1EFE8");
    private static final Color BARVA_LEPSI = Color.web("#CECBF6");
    private static final Color BARVA_NALEZENO = Color.web("#9FE1CB");

    private final AgendaSklady agenda;
    private final Runnable poZmene;

    private final Stage stage = new Stage();
    private final Pane platno = new Pane();
    private final ScrollPane scroll = new ScrollPane(new Group(platno));
    private final Label lblZoom = new Label();
    private double zoom = 1;
    private double sirkaObsahu = 900;

    private final ComboBox<enumPriorita> comboKriterium = new ComboBox<>();
    private final TextField txtK = new TextField();
    private final TextField txtId = new TextField();
    private final Label lblInfo = new Label();
    private final Label lblZprava = new Label();
    private final Label lblPoradi = new Label();
    private final Label lblPole = new Label();

    private final List<Produkt> pole = new ArrayList<>();
    private final Map<Integer, Double> poziceX = new HashMap<>();
    private final Map<String, Color> zvyrazneni = new HashMap<>();
    private Timeline animace;

    public HaldaOkno(AgendaSklady agenda, Runnable poZmene) {
        this.agenda = agenda;
        this.poZmene = poZmene;

        comboKriterium.getItems().addAll(enumPriorita.values());
        Button btnReorganizuj = new Button("Reorganizovat");
        btnReorganizuj.setOnAction(e -> reorganizuj());
        Button btnVybuduj = new Button("Vybudovat");
        btnVybuduj.setOnAction(e -> vybuduj());

        Button btnMax = new Button("Max");
        btnMax.setOnAction(e -> ukazMax());
        Button btnOdeberMax = new Button("Odebrat max");
        btnOdeberMax.setOnAction(e -> odeberMax());

        txtK.setPromptText("k");
        txtK.setPrefWidth(45);
        txtK.setOnAction(e -> select());
        Button btnSelect = new Button("Select(k)");
        btnSelect.setOnAction(e -> select());

        txtId.setPromptText("např. P005");
        txtId.setPrefWidth(100);
        txtId.setOnAction(e -> rank());
        Button btnRank = new Button("Rank(id)");
        btnRank.setOnAction(e -> rank());

        Button btnSirka = new Button("Do šířky");
        btnSirka.setOnAction(e -> projdi(eTypProhl.SIRKA));
        Button btnHloubka = new Button("Do hloubky");
        btnHloubka.setOnAction(e -> projdi(eTypProhl.HLOUBKA));

        Button btnMensi = new Button("−");
        btnMensi.setOnAction(e -> nastavZoom(zoom / 1.2));
        Button btnVetsi = new Button("+");
        btnVetsi.setOnAction(e -> nastavZoom(zoom * 1.2));
        Button btnCela = new Button("Celá halda");
        btnCela.setOnAction(e -> nastavZoom(zoomNaSirku()));

        HBox radek1 = new HBox(8, new Label("Kritérium:"), comboKriterium, btnReorganizuj, btnVybuduj,
                new Separator(Orientation.VERTICAL), btnMax, btnOdeberMax,
                new Separator(Orientation.VERTICAL), btnSirka, btnHloubka,
                new Separator(Orientation.VERTICAL), btnMensi, lblZoom, btnVetsi, btnCela);
        radek1.setAlignment(Pos.CENTER_LEFT);
        HBox radek2 = new HBox(8, new Label("k:"), txtK, btnSelect,
                new Separator(Orientation.VERTICAL), new Label("ID:"), txtId, btnRank,
                new Separator(Orientation.VERTICAL), lblInfo);
        radek2.setAlignment(Pos.CENTER_LEFT);
        VBox ovladani = new VBox(8, radek1, radek2);
        ovladani.setPadding(new Insets(10));

        lblZprava.setWrapText(true);
        lblPoradi.setWrapText(true);
        lblPoradi.setFont(Font.font("Monospaced", 12));
        lblPole.setWrapText(true);
        lblPole.setFont(Font.font("Monospaced", 12));
        VBox spodek = new VBox(6, lblZprava, lblPoradi, lblPole);
        spodek.setPadding(new Insets(10));

        BorderPane rozlozeni = new BorderPane();
        rozlozeni.setTop(ovladani);
        rozlozeni.setCenter(scroll);
        rozlozeni.setBottom(spodek);

        scroll.addEventFilter(ScrollEvent.SCROLL, e -> {
            if (e.isControlDown()) {
                nastavZoom(e.getDeltaY() > 0 ? zoom * 1.1 : zoom / 1.1);
                e.consume();
            }
        });

        stage.setTitle("Halda");
        stage.setScene(new Scene(rozlozeni, 1150, 650));
        stage.setOnHidden(e -> zastavAnimaci());
        nastavZoom(1);
    }

    public void zobraz() {
        prekresli();
        stage.show();
        stage.toFront();
        Platform.runLater(() -> nastavZoom(Math.max(0.6, zoomNaSirku())));
    }

    public boolean jeOtevrene() {
        return stage.isShowing();
    }

    public void prekresli() {
        comboKriterium.setValue(agenda.getKriterium());
        nactiHaldu();
        kresli();
        lblInfo.setText("prvků: " + (pole.size() - 1) + " | kritérium: " + agenda.getKriterium());
    }

    private void nastavZoom(double novyZoom) {
        zoom = Math.max(0.2, Math.min(2, novyZoom));
        platno.setScaleX(zoom);
        platno.setScaleY(zoom);
        lblZoom.setText(Math.round(zoom * 100) + " %");
    }

    private double zoomNaSirku() {
        double viditelna = scroll.getViewportBounds().getWidth();
        if (viditelna <= 0) viditelna = 1100;
        return Math.min(1, (viditelna - 10) / sirkaObsahu);
    }

    private void nactiHaldu() {
        pole.clear();
        pole.add(null);
        Iterator<Produkt> iterator = agenda.vytvorIteratorHaldy(eTypProhl.SIRKA);
        while (iterator.hasNext()) {
            pole.add(iterator.next());
        }

        poziceX.clear();
        List<Integer> inOrder = new ArrayList<>();
        inOrder(1, inOrder);
        for (int i = 0; i < inOrder.size(); i++) {
            poziceX.put(inOrder.get(i), 35 + i * ROZESTUP_X);
        }

        StringBuilder sb = new StringBuilder("pole: ");
        for (int i = 1; i < pole.size(); i++) {
            sb.append('[').append(i).append(']').append(pole.get(i).getId()).append(' ');
        }
        lblPole.setText(pole.size() > 1 ? sb.toString() : "pole: prázdné");
    }

    private void inOrder(int i, List<Integer> vysledek) {
        if (i >= pole.size()) return;
        inOrder(2 * i, vysledek);
        vysledek.add(i);
        inOrder(2 * i + 1, vysledek);
    }

    private double y(int i) {
        int uroven = 31 - Integer.numberOfLeadingZeros(i);
        return 40 + uroven * ROZESTUP_Y;
    }

    private String hodnota(Produkt p) {
        if (agenda.getKriterium() == enumPriorita.CENA) {
            return String.valueOf(p.getCena());
        }
        return String.valueOf(p.getMnozstvi());
    }

    private void kresli() {
        platno.getChildren().clear();

        if (pole.size() <= 1) {
            platno.getChildren().add(new Text(30, 40, "Halda je prázdná (pocet = 0)"));
            sirkaObsahu = 900;
            platno.setPrefSize(sirkaObsahu, 100);
            return;
        }

        double maxX = 0;
        double maxY = 0;
        int pocet = pole.size() - 1;

        for (int i = 2; i <= pocet; i++) {
            Line hrana = new Line(poziceX.get(i / 2), y(i / 2), poziceX.get(i), y(i));
            hrana.setStroke(Color.web("#888780"));
            platno.getChildren().add(hrana);
        }

        for (int i = 1; i <= pocet; i++) {
            Produkt p = pole.get(i);
            double x = poziceX.get(i);
            double yy = y(i);

            Color barva = zvyrazneni.getOrDefault(p.getId(), BARVA_UZEL);
            Circle kruh = new Circle(x, yy, POLOMER, barva);
            kruh.setStroke(Color.web("#5F5E5A"));
            kruh.setStrokeWidth(zvyrazneni.containsKey(p.getId()) ? 2 : 1);
            Tooltip.install(kruh, new Tooltip("[" + i + "] " + popis(p)));

            Text id = new Text(p.getId());
            id.setFont(Font.font(10));
            id.setX(x - id.getLayoutBounds().getWidth() / 2);
            id.setY(yy - 2);
            id.setMouseTransparent(true);

            Text hodnota = new Text(hodnota(p));
            hodnota.setFont(Font.font(9));
            hodnota.setX(x - hodnota.getLayoutBounds().getWidth() / 2);
            hodnota.setY(yy + 10);
            hodnota.setMouseTransparent(true);

            Text index = new Text("[" + i + "]");
            index.setFont(Font.font(9));
            index.setFill(Color.web("#888780"));
            index.setX(x - index.getLayoutBounds().getWidth() / 2);
            index.setY(yy - POLOMER - 3);
            index.setMouseTransparent(true);

            platno.getChildren().addAll(kruh, id, hodnota, index);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, yy);
        }

        sirkaObsahu = Math.max(900, maxX + 45);
        platno.setPrefSize(sirkaObsahu, maxY + 45);
    }

    private void zvyrazniLepsiNez(Produkt hledany) {
        Comparator<Produkt> komparator = AgendaSklady.vytvorKomparator(agenda.getKriterium());
        for (int i = 1; i < pole.size(); i++) {
            Produkt p = pole.get(i);
            if (komparator.compare(p, hledany) > 0) {
                zvyrazneni.put(p.getId(), BARVA_LEPSI);
            }
        }
        zvyrazneni.put(hledany.getId(), BARVA_NALEZENO);
    }

    private void reorganizuj() {
        enumPriorita typ = comboKriterium.getValue();
        if (typ == null) return;
        zastavAnimaci();
        zvyrazneni.clear();
        agenda.zmenKriteriumPriority(typ);
        poZmene.run();
        prekresli();
        lblZprava.setText("Reorganizace podle " + typ + ": pro i = pocet/2 až 1 se volá posunDolu(i), O(n). Kořen je teď "
                + (pole.size() > 1 ? pole.get(1).getId() : "–") + ".");
    }

    private void vybuduj() {
        zastavAnimaci();
        zvyrazneni.clear();
        agenda.vybudujPrioritniFrontu();
        poZmene.run();
        prekresli();
        lblZprava.setText("Vybudování: všechny produkty z BVS do pole, pak posunDolu od pocet/2 do 1, O(n).");
    }

    private void ukazMax() {
        zastavAnimaci();
        zvyrazneni.clear();
        Produkt max = agenda.zpristupniMaxProdukt();
        if (max == null) {
            lblZprava.setText("Halda je prázdná, zpristupniMax vrací null.");
        } else {
            zvyrazneni.put(max.getId(), BARVA_NALEZENO);
            lblZprava.setText("Max je vždy v kořeni pole[1]: " + popis(max));
        }
        kresli();
    }

    private void odeberMax() {
        zastavAnimaci();
        zvyrazneni.clear();
        Produkt max = agenda.odeberMaxProdukt();
        poZmene.run();
        prekresli();
        if (max == null) {
            lblZprava.setText("Halda je prázdná, odeberMax vrací null.");
            return;
        }
        if (pole.size() > 1) zvyrazneni.put(pole.get(1).getId(), BARVA_NALEZENO);
        kresli();
        lblZprava.setText("Odebrán " + max.getId() + " (z haldy, BVS i skladu). Poslední prvek šel do kořene a posunDolu(1) ho"
                + " spustil na místo, nový max: " + (pole.size() > 1 ? pole.get(1).getId() : "–") + ".");
    }

    private void select() {
        zastavAnimaci();
        zvyrazneni.clear();
        int k;
        try {
            k = Integer.parseInt(txtK.getText().trim());
        } catch (NumberFormatException e) {
            lblZprava.setText("Zadej k jako celé číslo.");
            kresli();
            return;
        }
        Produkt p = agenda.select(k);
        if (p == null) {
            lblZprava.setText("Select(" + k + ") = null, k musí být od 1 do " + (pole.size() - 1) + ".");
        } else {
            zvyrazniLepsiNez(p);
            lblZprava.setText("Select(" + k + ") = " + p.getId() + " (zeleně). Fialově je " + (k - 1)
                    + " produktů s vyšší prioritou. " + popis(p));
        }
        kresli();
    }

    private void rank() {
        zastavAnimaci();
        zvyrazneni.clear();
        String id = txtId.getText().trim();
        if (id.isEmpty()) {
            lblZprava.setText("Zadej ID.");
            kresli();
            return;
        }
        int rank = agenda.rank(id);
        if (rank < 0) {
            lblZprava.setText("Rank(" + id + ") = -1, produkt v haldě není.");
        } else {
            Produkt p = agenda.najdi(id);
            zvyrazniLepsiNez(p);
            lblZprava.setText("Rank(" + id + ") = " + rank + ": fialově jsou produkty, které mají vyšší prioritu. "
                    + popis(p));
        }
        kresli();
    }

    private void projdi(eTypProhl typ) {
        zastavAnimaci();
        zvyrazneni.clear();
        kresli();

        List<String> poradi = new ArrayList<>();
        Iterator<Produkt> iterator = agenda.vytvorIteratorHaldy(typ);
        while (iterator.hasNext()) poradi.add(iterator.next().getId());

        if (typ == eTypProhl.HLOUBKA) {
            lblZprava.setText("Do hloubky, pre-order (zásobník indexů): uzel → levé dítě 2i → pravé dítě 2i+1.");
        } else {
            lblZprava.setText("Do šířky: pole[1] až pole[pocet] po pořadí, tedy po úrovních zleva doprava.");
        }
        if (poradi.isEmpty()) return;

        double krok = poradi.size() <= 60 ? 400 : 12000.0 / poradi.size();
        animace = new Timeline();
        for (int i = 0; i < poradi.size(); i++) {
            int index = i;
            animace.getKeyFrames().add(new KeyFrame(Duration.millis(krok * (i + 1)), e -> {
                zvyrazneni.clear();
                zvyrazneni.put(poradi.get(index), BARVA_NALEZENO);
                lblPoradi.setText(String.join(" ", poradi.subList(0, index + 1)));
                kresli();
            }));
        }
        animace.play();
    }

    private void zastavAnimaci() {
        if (animace != null) animace.stop();
        animace = null;
        lblPoradi.setText("");
    }

    private String popis(Produkt p) {
        if (p == null) return "";
        return p.getId() + " | " + p.getNazev() + " | " + p.getKategorie() + " | cena: " + p.getCena()
                + " | množství: " + p.getMnozstvi() + " | " + p.getSklad();
    }
}
