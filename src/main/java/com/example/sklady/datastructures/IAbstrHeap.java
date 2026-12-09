package com.example.sklady.datastructures;

import com.example.sklady.enums.eTypProhl;

import java.util.Comparator;
import java.util.Iterator;

public interface IAbstrHeap<K, T> {
    void vybuduj(T[] prvky);
    void reorganizuj(Comparator<T> komparator);
    void zrus();
    boolean jePrazdny();
    void vloz(T prvek);
    T odeberMax();
    T zpristupniMax();
    T select(int k);
    void aktualizujPrioritu(K klic);
    int rank(K klic);
    T odeber(K klic);
    Iterator<T> vytvorIterator(eTypProhl typ);
}
