package com.strumenta.javacc;

import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Vocabulary;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.TerminalNode;
import org.javacc.parser.JavaCCGlobals;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snt.inmemantlr.GenericParser;
import org.snt.inmemantlr.memobjects.MemoryTuple;

import java.io.File;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpecialClassLoader extends ClassLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger(SpecialClassLoader.class);
    private final java.util.Map<String, byte[]> classMap = new java.util.HashMap<>();

    public SpecialClassLoader(ClassLoader parent) {
        super(parent);
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        byte[] bytes = classMap.get(name);
        if (bytes == null) {
            bytes = classMap.get(name.replace(".", "/"));
            if (bytes == null) {
                LOGGER.error("Could not find {}", name);
                return super.findClass(name);
            }
        }
        return defineClass(name, bytes, 0, bytes.length);
    }

    public void addClass(String className, byte[] bytes) {
        classMap.put(className, bytes);
    }
}

public class JavaConversionTest {
    private static final Logger LOGGER = LoggerFactory.getLogger(JavaConversionTest.class);
    private static GenericParser genericParser;
    private static Vocabulary vocabulary;
    private static int succeeded = 0;
    private static final Set<String> quarantinedFiles = new HashSet<>();

    static {
        // Add quarantined files - these files have known parsing issues (from Kotlin version)
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Ascii.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/CaseFormat.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/CharMatcher.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Defaults.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Enums.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Equivalence.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/FinalizableReferenceQueue.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/internal/Finalizer.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Joiner.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/MoreObjects.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Optional.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/PairwiseEquivalence.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Platform.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Preconditions.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Predicates.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/SmallCharMatcher.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Splitter.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Utf8.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/cache/CacheBuilderSpec.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/cache/LocalCache.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/cache/Striped64.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractBiMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractListMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractMapBasedMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractMapBasedMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractNavigableMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractSetMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractSortedKeySortedSetMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractSortedMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractSortedSetMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/AbstractTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ArrayListMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ArrayListMultimapGwtSerializationDependencies.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ArrayTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/CartesianList.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/CollectCollectors.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Collections2.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/CollectSpliterators.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/CompactHashMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/CompactHashSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/CompactLinkedHashMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Comparators.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/CompoundOrdering.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ConcurrentHashMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Cut.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/DenseImmutableTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/DescendingMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/EmptyImmutableListMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/EmptyImmutableSetMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/EnumBiMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/EnumMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/FilteredEntryMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/FilteredEntrySetMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/FilteredKeyMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/FilteredKeySetMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/FilteredMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/FilteredMultimapValues.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/FluentIterable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ForwardingMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ForwardingMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ForwardingMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ForwardingNavigableMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ForwardingSetMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ForwardingSortedMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ForwardingTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/GeneralRange.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/HashBasedTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/HashBiMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/HashMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/HashMultimapGwtSerializationDependencies.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableBiMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableBiMapFauxverideShim.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableCollection.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableEnumMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableEnumSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableList.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableListMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableMapEntrySet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableMapValues.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableRangeMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableRangeSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableSetMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableSortedMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableSortedMapFauxverideShim.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableSortedMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableSortedMultisetFauxverideShim.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableSortedSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableSortedSetFauxverideShim.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ImmutableTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Iterables.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Iterators.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/LexicographicalOrdering.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/LinkedHashMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/LinkedHashMultimapGwtSerializationDependencies.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/LinkedHashMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/LinkedHashMultisetGwtSerializationDependencies.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/LinkedListMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/LinkedListMultimapGwtSerializationDependencies.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Lists.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/MapDifference.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/MapMaker.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/MapMakerInternalMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Maps.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/MinMaxPriorityQueue.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/MoreCollectors.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Multimaps.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Multiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Multisets.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/MultitransformedIterator.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/MutableClassToInstanceMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/NaturalOrdering.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/NullsFirstOrdering.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/NullsLastOrdering.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ObjectArrays.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Ordering.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/PeekingIterator.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Platform.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Queues.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Range.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RangeMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RangeSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RegularContiguousSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RegularImmutableAsList.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RegularImmutableBiMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RegularImmutableList.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RegularImmutableMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RegularImmutableMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RegularImmutableSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RegularImmutableSortedMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RegularImmutableSortedSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RegularImmutableTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ReverseNaturalOrdering.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ReverseOrdering.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/RowSortedTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Sets.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SingletonImmutableBiMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SingletonImmutableList.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SingletonImmutableSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SingletonImmutableTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SortedIterable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SortedIterables.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SortedLists.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SortedMapDifference.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SortedMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SortedMultisetBridge.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SortedMultisets.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SortedSetMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SparseImmutableTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/StandardRowSortedTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/StandardTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Streams.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Synchronized.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Table.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Tables.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/TopKSelector.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/TransformedIterator.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/TransformedListIterator.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/TreeBasedTable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/TreeMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/TreeMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/TreeRangeMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/TreeRangeSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/TreeTraverser.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/UnmodifiableIterator.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/UnmodifiableListIterator.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/UnmodifiableSortedMultiset.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/escape/ArrayBasedCharEscaper.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/escape/ArrayBasedEscaperMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/escape/ArrayBasedUnicodeEscaper.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/escape/CharEscaper.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/escape/CharEscaperBuilder.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/escape/Escaper.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/escape/Escapers.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/escape/Platform.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/escape/UnicodeEscaper.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/eventbus/AllowConcurrentEvents.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/eventbus/AsyncEventBus.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/eventbus/DeadEvent.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/eventbus/Dispatcher.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/eventbus/EventBus.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/eventbus/Subscribe.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/eventbus/Subscriber.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/eventbus/SubscriberExceptionContext.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/eventbus/SubscriberExceptionHandler.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/eventbus/SubscriberRegistry.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/AbstractBaseGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/AbstractDirectedNetworkConnections.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/AbstractGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/AbstractGraphBuilder.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/AbstractNetwork.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/AbstractUndirectedNetworkConnections.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/AbstractValueGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/BaseGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ConfigurableMutableGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ConfigurableMutableNetwork.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ConfigurableMutableValueGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ConfigurableNetwork.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ConfigurableValueGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/DirectedGraphConnections.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/DirectedMultiNetworkConnections.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/DirectedNetworkConnections.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/EdgesConnecting.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ElementOrder.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/EndpointPair.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ForwardingGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ForwardingNetwork.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ForwardingValueGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/Graph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/GraphBuilder.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/GraphConnections.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/GraphConstants.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/Graphs.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ImmutableGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ImmutableNetwork.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ImmutableValueGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/IncidentEdgeSet.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/MapIteratorCache.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/MapRetrievalCache.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/MutableGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/MutableNetwork.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/MutableValueGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/Network.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/NetworkBuilder.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/NetworkConnections.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/PredecessorsFunction.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/StandardMutableGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/StandardMutableNetwork.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/StandardMutableValueGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/StandardNetwork.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/StandardValueGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/SuccessorsFunction.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/Traverser.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/UndirectedGraphConnections.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/UndirectedMultiNetworkConnections.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/UndirectedNetworkConnections.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ValueGraph.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/ValueGraphBuilder.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/ListMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Multimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/MultimapBuilder.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/Serialization.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/SetMultimap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/collect/WellBehavedMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/EndpointPairIterator.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/graph/MultiEdgesConnecting.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/AbstractHasher.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/BloomFilter.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/BloomFilterStrategies.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/Crc32cHashFunction.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/FarmHashFingerprint64.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/Funnels.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/HashCode.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/Hashing.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/LittleEndianByteArray.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/Murmur3_128HashFunction.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/Murmur3_32HashFunction.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/hash/Striped64.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/html/HtmlEscapers.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/io/BaseEncoding.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/io/Files.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/io/LineBuffer.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/io/LittleEndianDataOutputStream.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/io/MoreFiles.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/io/Resources.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/math/BigIntegerMath.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/math/DoubleMath.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/math/DoubleUtils.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/math/IntMath.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/math/LongMath.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/math/Quantiles.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/net/HostAndPort.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/net/InetAddresses.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/net/InternetDomainName.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/net/MediaType.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/net/PercentEscaper.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/Booleans.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/Bytes.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/Chars.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/Doubles.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/Floats.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/ImmutableDoubleArray.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/ImmutableIntArray.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/ImmutableLongArray.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/Ints.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/Longs.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/ParseRequest.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/Primitives.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/Shorts.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/UnsignedBytes.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/UnsignedInts.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/primitives/UnsignedLongs.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/reflect/ClassPath.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/reflect/Invokable.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/reflect/MutableTypeToInstanceMap.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/reflect/Reflection.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/reflect/TypeResolver.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/reflect/TypeToken.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/reflect/Types.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/AbstractCatchingFuture.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/AbstractTransformFuture.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/AggregateFuture.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/AggregateFutureState.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/AtomicDoubleArray.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/CollectionFuture.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/CombinedFuture.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/CycleDetectingLockFactory.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/ForwardingExecutorService.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/Futures.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/FuturesGetChecked.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/ListenerCallQueue.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/ListeningExecutorService.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/MoreExecutors.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/ServiceManager.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/Striped.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/TrustedListenableFutureTask.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/util/concurrent/WrappingExecutorService.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/xml/XmlEscapers.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/thirdparty/publicsuffix/PublicSuffixType.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/thirdparty/publicsuffix/TrieParser.java");
    }

    @BeforeAll
    public static void setup() throws Exception {
        File file = new File("src/test/resources/java.jj");
        String grammarName = capitalizeFirst(getNameWithoutExtension(file));

        JavaCCGlobals.reInit();
        JavaCCGrammar javaCCGrammar = JavaCCLoader.loadJavaCCGrammar(file);
        AntlrGrammar antlrGrammar = JavaCCToAntlrConverter.convertToAntlr(javaCCGrammar, grammarName);
        genericParser = antlrGrammar.genericParser();

        // Find the lexer from compiled objects
        MemoryTuple element = null;
        for (MemoryTuple obj : genericParser.getAllCompiledObjects()) {
            if (obj.isLexer()) {
                element = obj;
                break;
            }
        }
        if (element == null) {
            throw new RuntimeException("No lexer found in compiled objects");
        }

        SpecialClassLoader specialClassLoader = new SpecialClassLoader(JavaConversionTest.class.getClassLoader());
        element.getByteCodeObjects().forEach(obj ->
            specialClassLoader.addClass(obj.getClassName(), obj.getBytes()));

        Class<?> lexerClass = specialClassLoader.loadClass("JavaLexer");
        Field vocabField = lexerClass.getField("VOCABULARY");
        vocabulary = (Vocabulary) vocabField.get(null);
    }

    private static String getNameWithoutExtension(File file) {
        String name = file.getName();
        int lastDot = name.lastIndexOf('.');
        if (lastDot > 0) {
            return name.substring(0, lastDot);
        }
        return name;
    }

    private static String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return Character.toUpperCase(str.charAt(0)) + str.substring(1);
    }

    private static ParseTreeNode toParseTree(ParserRuleContext node, Vocabulary vocabulary) {
        String nodeName = node.getClass().getSimpleName();
        if (nodeName.endsWith("Context")) {
            nodeName = nodeName.substring(0, nodeName.length() - "Context".length());
        }
        ParseTreeNode res = new ParseTreeNode(nodeName);
        
        if (node.children != null) {
            for (ParseTree child : node.children) {
                if (child instanceof ParserRuleContext) {
                    res.child(toParseTree((ParserRuleContext) child, vocabulary));
                } else if (child instanceof TerminalNode) {
                    TerminalNode termNode = (TerminalNode) child;
                    res.child(new ParseTreeLeaf(
                        vocabulary.getSymbolicName(termNode.getSymbol().getType()),
                        termNode.getText()));
                }
            }
        }
        return res;
    }

    @Test
    public void loadJavaParser() throws Exception {
        String code = "class A { }";
        ParserRuleContext ast = genericParser.parse(code);
        ParseTreeNode parseTree = toParseTree(ast, vocabulary);
        String expected = "CompilationUnit\n" +
                "  Modifiers\n" +
                "  ClassOrInterfaceDeclaration\n" +
                "    T:CLASS[class]\n" +
                "    SimpleName\n" +
                "      Identifier\n" +
                "        T:IDENTIFIER[A]\n" +
                "    ClassOrInterfaceBody\n" +
                "      T:LBRACE[{]\n" +
                "      T:RBRACE[}]\n" +
                "  T:EOF[<EOF>]\n";
        assertEquals(expected, parseTree.multiLineString());
    }

    @Test
    public void canParseAllGuava() {
        File guavaSrc = new File("src/test/resources/guava-src");
        parseDir(guavaSrc);
        LOGGER.warn("Skipped {} quarantined Java files ({} succeeded)", quarantinedFiles.size(), succeeded);
    }

    private void parseDir(File src) {
        File[] files = src.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                parseDir(file);
            } else if (file.isFile() && file.getName().endsWith(".java")) {
                try {
                    parseJavaFile(file);
                    if (quarantinedFiles.contains(file.toString())) {
                        throw new RuntimeException("Quarantined file " + file + " succeeded, please update quarantined list");
                    }
                } catch (Exception e) {
                    if (!quarantinedFiles.contains(file.toString())) {
                        throw e;
                    }
                }
            }
        }
    }

    private void parseJavaFile(File javaFile) {
        System.out.println("Parsing " + javaFile);
        try {
            genericParser.parse(javaFile);
            succeeded++;
        } catch (Exception e) {
            throw new RuntimeException("Issue parsing " + javaFile, e);
        }
    }
}

