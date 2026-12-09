package com.example.sklady.datastructures;

import com.example.sklady.enums.eTypProhl;

import java.util.*;
import java.util.function.Function;

public class AbstrHeap<K, T> implements IAbstrHeap<K, T> {
    // готво
    private T[] pole;
    private int pocet;
    private Comparator<T> komparator;
    private final Function<T, K> klic;
    private HashMap<K, Integer> indexy = new HashMap<>(); //хешмапа для пошуку О(1)
    // готово

    public AbstrHeap(Comparator<T> komparator, Function<T, K> klic) {
        this.pole = (T[]) new Object[11]; // старт з 11 якщо треба буде то розшириться методом zvetsi
        this.pocet = 0;
        this.komparator = komparator;
        this.klic = klic;
    }
    // готово
    private void zvetsi() {
        pole = Arrays.copyOf(pole, pole.length * 2); // створить новий масив з подвоєнною довжиною
    }
    // готово
    private boolean porovnej(T a, T b) { // чи А важливіша за В
        return komparator.compare(a, b) > 0;
    }
    // готово
    private void vymen(int i, int j) { // просто міняє місцями
        T temp = pole[i];
        pole[i] = pole[j];
        pole[j] = temp;
        indexy.put(klic.apply(pole[i]), i);
        indexy.put(klic.apply(pole[j]), j);
    }
    // готово
    private void posunDolu(int i) { // передача числа суваного вниз
        while (2 * i <= pocet) { // дивиться чи є хоча б ліве дитя
            int dite = 2 * i; // по замовчуванню рахуємо ліве дитя кращим
            if (dite + 1 <= pocet && porovnej(pole[dite + 1], pole[dite])) { // порівнюванна важливості 2 дітей
                dite = dite + 1; // якщо права краща робить її як кращою
            }
            if (porovnej(pole[dite], pole[i])) { // якщо дитина краще за батька
                vymen(i, dite); // поміняй їх місцями
                i = dite;
            } else {
                break;
            }
        }
    }
    // готово
    private void posunNahoru(int i) {
        while (i > 1 && porovnej(pole[i], pole[i/2])) { // тут якраз і провірка аби предка з нічим не порівнювати
            vymen(i, i/2); // викликаємо рекіровку бо формула знайти батька i / 2
            i = i/2; // ну і зміщення для подальшої перевірки
        }
    }
    @Override // готово
    public void vybuduj(T[] prvky) {
        if (prvky == null) {
            return;
        }
        pole = (T[]) new Object[prvky.length + 1]; // нове поле
        pocet = 0; // робим нульовивй для проходу по циклу та коректної вставки
        indexy.clear();
        for (T p : prvky) {
            if (p != null) { // просто по порядку вставка продуктів
                pocet++;
                pole[pocet] = p;
                indexy.put(klic.apply(p), pocet);
            }
        }
        for (int i = pocet / 2; i >= 1; i--) { // іде з найнищого до найвищого по циклу
            posunDolu(i);
        }
    }

    @Override // готово
    public void reorganizuj(Comparator<T> novyKomparator) {
        if (novyKomparator == null) {
            return;
        }
        komparator = novyKomparator; // у нас уже є вибудувано тільки перебудувати треба по новій пріоріті
        for (int i = pocet / 2; i >= 1; i--) { // від найнищого до найвищого
            posunDolu(i);
        }
    }

    @Override // готово
    public void zrus() {
        pocet = 0;
        indexy.clear();
    }

    @Override // готово
    public boolean jePrazdny() {
        return pocet == 0; // логічно якщо кількість не зросла то нічого і не добавилось
    }

    @Override // готово
    public void vloz(T prvek) {
        if (prvek == null) { // на випадок якщо кинуть null
            return;
        }

        if (pocet+1 >= pole.length) { // провірка на вмістимість
            zvetsi();
        }
        pocet++;
        pole[pocet] = prvek;
        indexy.put(klic.apply(prvek), pocet);
        posunNahoru(pocet);
    }

    @Override // готово
    public T odeberMax() {
        if (jePrazdny()) {
            return null;
        }
        T max = pole[1]; // зберігаємо максимум
        indexy.remove(klic.apply(max));
        pole[1] = pole[pocet]; // останній на верх
        pole[pocet] = null; // удаляємо останній бо видалили корінь тобто на 1 меньше стало
        pocet--; // зменшуємо кількість
        if (pocet >= 1) {
            indexy.put(klic.apply(pole[1]), 1);
        }
        posunDolu(1); // зміщує на свій рівень
        return max;
    }

    @Override // готово
    public T zpristupniMax() {
        if (jePrazdny()) {
            return null;
        }
        return pole[1]; // томущо я починав з 1 а не з 0
    }

    @Override // майже готово
    public T select(int k) {
        if (k < 1 || k > pocet) { // найціннійший це 1 корінь і що б не виходило за саму купу
            return null;
        }
        AbstrHeap<K, T> kopie = new AbstrHeap<>(komparator, klic); // створюємо копію
        kopie.vybuduj(Arrays.copyOfRange(pole, 1, pocet + 1)); // вибудовуємо з 1 по на один більше
        T vysledek = null; // винульовуємо що б зберігся
        for (int j = 0; j < k; j++) {
            vysledek = kopie.odeberMax();
        }
        return vysledek;
    }

    @Override // готово
    public void aktualizujPrioritu(K id) {
        if (!indexy.containsKey(id)) { // чи є такйи ід у купі взагалі?
            return;
        }
        // так аби не морочити голову з тим де повинно що бути бере вставляє в аргумент індекс в мапі та посуває в потрібне місце
        posunNahoru(indexy.get(id));
        posunDolu(indexy.get(id));
        // в будьякому пипадку це виключаючі методи бо там провірка чи підійде
    }

    @Override // готово
    public int rank(K id) { // поверне скільки важливіших в купі того що на айді
        if (!indexy.containsKey(id)) { // якщо неіснує
            return -1;
        }
        T hledany = pole[indexy.get(id)];
        int pocetLepsich = 0; // саме що повернетьсяя
        for (int i = 1; i <= pocet; i++) { // прохід по всім з початку крім самого себе це в porovnej
            if (porovnej(pole[i], hledany)) { // саме порівнювання чи кращий
                pocetLepsich++; // ріст того що кращий
            }
        }
        return pocetLepsich;
    }

    @Override // готово
    public T odeber(K id) {
        if (!indexy.containsKey(id)) { // перевірка наявності
            return null;
        }
        int i = indexy.get(id); // дістаємо індекс по мапі
        T odebrany = pole[i]; // що б вернути видалений
        indexy.remove(id); // видаляємо з мапи
        T posledni = pole[pocet]; // останній зберігаємо
        pole[i] = posledni; // ставимо останній на місце видаленого
        pole[pocet] = null; // останній винулюємо
        pocet--; // зменшуємо кількість продкутів
        if (i <= pocet) {
            indexy.put(klic.apply(posledni), i); // взаписуємо що posledni тепер на і
            posunNahoru(indexy.get(klic.apply(posledni)));
            posunDolu(indexy.get(klic.apply(posledni)));
        }
        return odebrany;
    }

    @Override // буде
    public Iterator<T> vytvorIterator(eTypProhl typ) {
        if (typ == eTypProhl.HLOUBKA) {
            return new IteratorHloubka();
        }
        return new IteratorSirka();
    }

    private  class IteratorSirka implements  Iterator<T> {
        int i = 1;

        @Override
        public boolean hasNext() {
            return i <= pocet;
        }

        @Override
        public T next() {
            if (!hasNext()) throw new NoSuchElementException();
            i++;
            return pole[i - 1];
        }
    }

    private class IteratorHloubka implements Iterator<T> {
        private final AbstrLIFO<Integer> zasobnik = new AbstrLIFO<>();

        IteratorHloubka() {
            if (pocet >= 1) {
                zasobnik.vloz(1);
            }
        }

        @Override
        public boolean hasNext() {
            return !zasobnik.jePrazdny();
        }

        @Override
        public T next() {
            if (!hasNext()) throw new NoSuchElementException();
            int idx = zasobnik.odeber();
            if (2 * idx + 1 <= pocet) {
                zasobnik.vloz(2 * idx + 1);
            }
            if (2 * idx <= pocet) {
                zasobnik.vloz(2 * idx);
            }
            return pole[idx];
        }
    }
}
