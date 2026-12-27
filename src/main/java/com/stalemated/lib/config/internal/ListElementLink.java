package com.stalemated.lib.config.internal;

import com.stalemated.lib.config.ConfigManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.IntStream;

public final class ListElementLink<P, E> {

    private static final int NOT_IN_LIST = -1;

    private final ConfigManager<P> owner;
    private final Function<P, List<E>> list;
    private int index;
    private E known;
    private List<E> neighbours;

    private ListElementLink(ConfigManager<P> owner, Function<P, List<E>> list, int index, E known, List<E> neighbours) {
        this.owner = owner;
        this.list = list;
        this.index = index;
        this.known = known;
        this.neighbours = neighbours;
    }

    public static <P, E> ListElementLink<P, E> toNew(ConfigManager<P> owner, Function<P, List<E>> list) {
        return new ListElementLink<>(owner, list, NOT_IN_LIST, null, List.of());
    }

    public static <P, E> ListElementLink<P, E> to(ConfigManager<P> owner, Function<P, List<E>> list, int index) {
        return toEach(owner, list).get(index);
    }

    public static <P, E> List<ListElementLink<P, E>> toEach(ConfigManager<P> owner, Function<P, List<E>> list) {
        List<E> elements = new ArrayList<>(list.apply(owner.get()));
        List<ListElementLink<P, E>> links = new ArrayList<>(elements.size());
        for (int index = 0; index < elements.size(); index++) {
            links.add(new ListElementLink<>(owner, list, index, elements.get(index), elements));
        }
        return links;
    }

    public ConfigManager<P> owner() {
        return owner;
    }

    public E element() {
        return known;
    }

    public boolean isInList() {
        return index != NOT_IN_LIST;
    }

    public Optional<E> find() {
        List<E> elements = savedElements();
        int position = positionIn(elements);
        if (position == NOT_IN_LIST) return Optional.empty();

        follow(position, elements.get(position), elements);
        return Optional.of(known);
    }

    public void write(E element) {
        List<E> before = savedElements();
        int position = isInList() ? requirePositionIn(before) : before.size();
        List<E> written = new ArrayList<>(before);
        put(written, position, element);

        owner.modify(config -> put(list.apply(config), position, element));
        if (same(before, savedElements())) return;

        follow(position, element, written);
        find();
    }

    public boolean remove() {
        if (!holdsKnownAt(index, savedElements())) return false;

        int removed = index;
        owner.modify(config -> list.apply(config).remove(removed));
        return true;
    }

    private int requirePositionIn(List<E> elements) {
        int position = positionIn(elements);
        if (position == NOT_IN_LIST) {
            throw new ListElementLostException("Element " + index + " of the list of '" + owner.getName()
                    + "' was removed or replaced while it was being edited; the list has " + elements.size() + " elements");
        }
        return position;
    }

    private static <E> void put(List<E> elements, int position, E element) {
        if (position == elements.size()) {
            elements.add(element);
        } else {
            elements.set(position, element);
        }
    }

    private void follow(int position, E element, List<E> elements) {
        index = position;
        known = element;
        neighbours = elements;
    }

    private int positionIn(List<E> elements) {
        if (holdsKnownAt(index, elements)) return index;

        int[] matches = positionsOf(known, elements);
        if (matches.length == 1 && positionsOf(known, neighbours).length == 1) return matches[0];

        boolean editedInPlace = isWithin(index, elements)
                && elements.size() >= neighbours.size()
                && positionsOf(elements.get(index), neighbours).length == 0;
        return editedInPlace ? index : NOT_IN_LIST;
    }

    private boolean holdsKnownAt(int position, List<E> elements) {
        return isWithin(position, elements) && same(elements.get(position), known);
    }

    private int[] positionsOf(E element, List<E> elements) {
        return IntStream.range(0, elements.size()).filter(position -> same(elements.get(position), element)).toArray();
    }

    private static boolean isWithin(int position, List<?> elements) {
        return position >= 0 && position < elements.size();
    }

    private boolean same(Object first, Object second) {
        return owner.getOptionTree().sameValue(first, second);
    }

    private List<E> savedElements() {
        return new ArrayList<>(list.apply(owner.get()));
    }
}
