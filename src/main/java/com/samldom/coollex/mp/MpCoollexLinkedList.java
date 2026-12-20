/**
 * Copyright 2025-2027 The MP-Cool-lex-Java Contributors, see the CONTRIBUTORS file.
 *
 * <p>Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * <p>http://www.apache.org/licenses/LICENSE-2.0
 *
 * <p>Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.samldom.coollex.mp;

import static java.util.Spliterators.emptySpliterator;

import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import com.samldom.util.iter.Seq;

/**
 * The <em>cool-lex</em> order and associated algorithms for multiset permutations were invented by
 * Aaron Williams. Hats off.
 *
 * <p>See <a href= "https://epubs.siam.org/doi/abs/10.1137/1.9781611973068.107">
 * https://epubs.siam.org/doi/abs/10.1137/1.9781611973068.107</a>.
 *
 * <p>See <b>Algorithm 1</b> in section <b>3. Algorithms</b>. <hr/>
 */
public class MpCoollexLinkedList {

  private MpCoollexLinkedList() {
    throw new Error("Suppressed instantiation");
  }

  static class Algorithm<T extends Comparable<? super T>> {
    Node<T> h, i, j; // variable names as in the paper

    /**
     * @param multiset non-empty, containing non-null elements.
     */
    Algorithm(T[] multiset) {
      Arrays.sort(multiset);

      int counter = multiset.length - 1;

      h = j = new Node<>(multiset[counter]);
      while (--counter >= 0) {
        i = j;
        j = j.next = new Node<>(multiset[counter]);
      }
    }

    /** End of algorithm? */
    boolean hasNext() {
      return j.next != null || j.compareTo(h) < 0;
    }

    /** Advances to the next permutation. */
    void next() {
      Node<T> s, t;
      if (j.next != null && i.compareTo(j.next) >= 0) {
        s = j;
      } else {
        s = i;
      }

      t = s.next;
      s.next = t.next;
      t.next = h;

      if (t.compareTo(h) < 0) {
        i = t;
      }

      j = i.next;
      h = t;
    }

    @Override
    public String toString() {
      StringBuilder buf = new StringBuilder();
      Node<T> tmp = h;
      do {
        buf.append(tmp.value);
      } while ((tmp = tmp.next) != null);
      return buf.toString();
    }
  }

  private static class Node<T extends Comparable<? super T>> implements Comparable<Node<T>> {
    final T value;
    Node<T> next;

    Node(T value) {
      this.value = value;
    }

    @Override
    public int compareTo(Node<T> o) {
      return value.compareTo(o.value);
    }
  }

  private static class MultisetPermutationsIterator<T extends Comparable<? super T>>
      implements Iterator<Iterator<T>> {

    private Iterator<Iterator<T>> delegate;

    MultisetPermutationsIterator(Algorithm<T> permutator) {
      delegate =
          new Iterator<Iterator<T>>() {

            @Override
            public Iterator<T> next() {
              delegate =
                  new Iterator<Iterator<T>>() {

                    @Override
                    public boolean hasNext() {
                      return permutator.hasNext();
                    }

                    @Override
                    public Iterator<T> next() {
                      if (!permutator.hasNext()) {
                        throw new NoSuchElementException();
                      }
                      permutator.next();
                      return new PermutationElementsIterator<>(permutator.h);
                    }

                    @Override
                    public void forEachRemaining(Consumer<? super Iterator<T>> elementsConsumer) {
                      if (permutator.hasNext()) {
                        permutator.next();
                        coollexSeq(permutator)
                            .forEach(
                                elemSeq ->
                                    elementsConsumer.accept(
                                        new PermutationElementsIterator<>(permutator.h)));
                      }
                    }
                  };
              return new PermutationElementsIterator<>(permutator.h);
            }

            @Override
            public boolean hasNext() {
              return true;
            }
          };
    }

    @Override
    public boolean hasNext() {
      return delegate.hasNext();
    }

    @Override
    public Iterator<T> next() {
      return delegate.next();
    }
  }

  private static class PermutationElementsIterator<T extends Comparable<? super T>>
      implements Iterator<T> {
    private Node<T> curr;

    PermutationElementsIterator(Node<T> curr) {
      this.curr = curr;
    }

    @Override
    public boolean hasNext() {
      return curr != null;
    }

    @Override
    public T next() {
      Node<T> c = curr;
      if (c == null) {
        throw new NoSuchElementException();
      }
      curr = c.next;
      return c.value;
    }

    @Override
    public void forEachRemaining(Consumer<? super T> action) {
      if (curr != null) {
        elementsSeq(curr).forEach(action);
        curr = null;
      }
    }
  }

  /**
   * Generates multiset permutations. The generation is lazy and governed by invoking {@link
   * Iterator#next()} methods. The generation order is as in Section 3, Algorithms, p. 992. This
   * order differs from Cool-lex in that the Cool-lex' last permutation is generated first.
   *
   * <p>In other words, applying a circular shift by one position to the left to this method's
   * generation order yields the Cool-lex order.
   *
   * <p>The permutations of the multiset {@code {"A", "B", "A"} } are then:
   *
   * <table border=1>
   * <tr><th>Cool-lex<th>This method's generation order
   * <tr><td>ABA<td>BAA
   * <tr><td>AAB<td>ABA
   * <tr><td>BAA<td>AAB
   * </table>
   *
   * <p>The permutations of the multiset {@code {1, 2, 3, 2} } are then:
   *
   * <table border=1>
   * <tr><th>Cool-lex<th>This method's generation order
   * <tr><td>1322<td>3221
   * <tr><td>3122<td>1322
   * <tr><td>2312<td>3122
   * <tr><td>1232<td>2312
   * <tr><td>2132<td>1232
   * <tr><td>3212<td>2132
   * <tr><td>2321<td>3212
   * <tr><td>2231<td>2321
   * <tr><td>1223<td>2231
   * <tr><td>2123<td>1223
   * <tr><td>2213<td>2123
   * <tr><td>3221<td>2213
   * </table>
   *
   * @param multiset to permute. <strong>Note</strong>: it may be modified by this method.
   * @return an empty iterator if the multiset is empty; the generated permutations otherwise.
   */
  public static <T extends Comparable<? super T>> Iterator<Iterator<T>> multisetPermutations(
      T[] multiset) {
    return multiset.length == 0
        ? Collections.emptyIterator()
        : new MultisetPermutationsIterator<>(new Algorithm<>(multiset));
  }

  /**
   * Generates multiset permutations. The generation is lazy and governed by affirmative feedback by
   * the API client via the predicate passed to {@link Seq#doWhile(Predicate)} methods. The
   * generation order is as in Section 3, Algorithms, p. 992. This order differs from Cool-lex in
   * that the Cool-lex' last permutation is generated first. See {@link
   * #multisetPermutations(Comparable[])} for details.
   *
   * @param multiset to permute. <strong>Note</strong>: it may be modified by this method.
   * @return an empty sequence if the multiset is empty; the generated permutations otherwise.
   */
  public static <T extends Comparable<? super T>> Seq<Seq<T>> multisetPermutationsSeq(
      T[] multiset) {
    return multiset.length == 0
        ? yield -> {} // empty sequence
        : coollexSeq(new Algorithm<>(multiset));
  }

  private static <T extends Comparable<? super T>> Seq<Seq<T>> coollexSeq(Algorithm<T> coollex) {
    return yield -> {
      for (; yield.test(elementsSeq(coollex.h)) && coollex.hasNext(); coollex.next())
        ;
    };
  }

  private static <T extends Comparable<? super T>> Seq<T> elementsSeq(Node<T> from) {
    return yield -> { // assert from != null
      for (Node<T> curr = from; yield.test(curr.value) && (curr = curr.next) != null; )
        ;
    };
  }

  /**
   * Generates multiset permutations. The generation is lazy and governed by invoking {@link
   * Spliterator#tryAdvance(Consumer)} methods. The generation order is as in Section 3, Algorithms,
   * p. 992. This order differs from Cool-lex in that the Cool-lex' last permutation is generated
   * first. See {@link #multisetPermutations(Comparable[])} for details.
   *
   * <p>The spliterators are {@link Spliterator#ORDERED ordered} and {@link Spliterator#NONNULL}.
   *
   * <p>Permutation spliterators are, in addition, {@link Spliterator#SIZED sized}. Multiset
   * permutations spliterators will be sized if the value of the multinomial coefficient supplied is
   * a positive number. It shall be an <em>accurate</em> value.
   *
   * @param multiset to permute. <strong>Note</strong>: it may be modified by this method.
   * @param supplyMultinomialCoefficient supplier of an accurate value for {@code C(n; k1, k2, ...,
   *     km)}, or any non-positive integer if: the computation would be too expensive, the result
   *     would be too large to fit in a long, etc.
   * @return an empty spliterator if the multiset is empty; the generated permutations otherwise.
   */
  public static <T extends Comparable<? super T>>
      Spliterator<Spliterator<T>> multisetPermutationsSpliterator(
          T[] multiset, Function<T[], Long> supplyMultinomialCoefficient) {
    return multiset.length == 0
        ? emptySpliterator()
        : new MpSplit<>(
            multiset.length,
            supplyMultinomialCoefficient.apply(multiset),
            new Algorithm<>(multiset));
  }

  /**
   * Multiset permutations spliterator yielding permutation spliterators, each yielding permutation
   * elements on their end.
   *
   * @param <T> the type of elements yielded by permitation spliterators, comparable and non-null.
   */
  private static class MpSplit<T extends Comparable<? super T>>
      implements Spliterator<Spliterator<T>> {

    private static final int DEFAULT_CHARACTERISTICS = ORDERED | NONNULL;
    private static final int ALSO_SIZED = DEFAULT_CHARACTERISTICS | SIZED;

    private final long size;
    private final int characteristics;
    private final Algorithm<T> coollex;
    private final ElementsSpliterator<T> elementsSpliterator;

    private boolean subseq; // true if at least one permutation spliterator is yielded

    /**
     * @param pSize the size of permutation spliterators; in other words, the number of elements in
     *     a permutation.
     * @param mpSize the size of this multiset permutations spliterator; in other words, the
     *     multinomial coefficient--if known, non-positive number--if unknown.
     * @param coollex
     */
    MpSplit(long pSize, long mpSize, Algorithm<T> coollex) {
      this.coollex = coollex;
      this.elementsSpliterator = new ElementsSpliterator<T>(pSize);

      if (mpSize <= 0) {
        this.size = Long.MAX_VALUE;
        this.characteristics = DEFAULT_CHARACTERISTICS;
      } else {
        this.size = mpSize;
        this.characteristics = ALSO_SIZED;
      }
    }

    @Override
    public boolean tryAdvance(Consumer<? super Spliterator<T>> action) {
      if (subseq) {
        if (!coollex.hasNext()) {
          return false;
        }
        coollex.next();
      }
      subseq = true;
      return yieldElements(action);
    }

    private boolean yieldElements(Consumer<? super Spliterator<T>> receiver) {
      elementsSpliterator.seek(coollex.h);
      receiver.accept(elementsSpliterator);
      return true;
    }

    @Override
    public Spliterator<Spliterator<T>> trySplit() {
      return null;
    }

    @Override
    public long estimateSize() {
      return size;
    }

    @Override
    public int characteristics() {
      return characteristics;
    }

    @Override
    public void forEachRemaining(Consumer<? super Spliterator<T>> elementsConsumer) {
      if (subseq == false) {
        subseq = true;
        coollexSeq(coollex).doWhile(elemSeq -> yieldElements(elementsConsumer));
      } else if (coollex.hasNext()) {
        coollex.next();
        coollexSeq(coollex).doWhile(elemSeq -> yieldElements(elementsConsumer));
      }
    }
  }

  private static class ElementsSpliterator<T extends Comparable<? super T>>
      implements Spliterator<T> {

    private static final int CHARACTERISTICS = ORDERED | SIZED | NONNULL;
    private final long size;

    private Node<T> curr;

    ElementsSpliterator(long size) {
      this.size = size;
    }

    void seek(Node<T> curr) {
      this.curr = curr;
    }

    @Override
    public boolean tryAdvance(Consumer<? super T> action) {
      if (curr == null) {
        return false;
      }
      action.accept(curr.value);
      curr = curr.next;
      return true;
    }

    @Override
    public long estimateSize() {
      return size;
    }

    @Override
    public Spliterator<T> trySplit() {
      return null;
    }

    @Override
    public int characteristics() {
      return CHARACTERISTICS;
    }

    @Override
    public void forEachRemaining(Consumer<? super T> action) {
      if (curr != null) {
        elementsSeq(curr).forEach(action);
        curr = null;
      }
    }
  }
}
