package com.sie.snest.cloudedge.dag;

import org.jgrapht.Graph;
import org.jgrapht.alg.connectivity.KosarajuStrongConnectivityInspector;
import org.jgrapht.alg.interfaces.ShortestPathAlgorithm;
import org.jgrapht.alg.interfaces.StrongConnectivityAlgorithm;
import org.jgrapht.alg.shortestpath.DijkstraShortestPath;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.DirectedAcyclicGraph;
import org.jgrapht.graph.builder.GraphTypeBuilder;
import org.jgrapht.nio.IntegerIdProvider;
import org.jgrapht.nio.json.JSONExporter;
import org.jgrapht.nio.json.JSONImporter;
import org.jgrapht.util.SupplierUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.StringReader;
import java.util.Iterator;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * @Description
 * @Author kinven
 * @Date 2024/5/9 17:43
 */
public class DagTest {

    private Graph<String, DefaultEdge> graph;
    @BeforeEach
    public void init() {
        graph = new DefaultDirectedGraph<String, DefaultEdge>(DefaultEdge.class);
        graph.addVertex("a");
        graph.addVertex("b");
        graph.addVertex("c");
        graph.addVertex("d");
        graph.addVertex("e");
        graph.addEdge("a", "b");
        graph.addEdge("b", "d");
        graph.addEdge("d", "c");
        graph.addEdge("c", "e");
    }

    @Test
    public void testConstructingADirectedAcyclicGraph() {
        // 创建一个新的DAG
        // computes all the strongly connected components of the directed graph
        StrongConnectivityAlgorithm<String, DefaultEdge> scAlg =
                new KosarajuStrongConnectivityInspector<>(graph);
        List<Graph<String, DefaultEdge>> stronglyConnectedSubgraphs =
                scAlg.getStronglyConnectedComponents();

        // prints the strongly connected components
        System.out.println("Strongly connected components:");
        for (int i = 0; i < stronglyConnectedSubgraphs.size(); i++) {
            System.out.println(stronglyConnectedSubgraphs.get(i));
        }
        System.out.println();

        // Prints the shortest path from vertex i to vertex c. This certainly
        // exists for our particular directed graph.
        System.out.println("Shortest path from a to c:");
        DijkstraShortestPath<String, DefaultEdge> dijkstraAlg =
                new DijkstraShortestPath<>(graph);
        ShortestPathAlgorithm.SingleSourcePaths<String, DefaultEdge> iPaths = dijkstraAlg.getPaths("a");
        System.out.println(iPaths.getPath("c") + "\n");

        // Prints the shortest path from vertex c to vertex i. This path does
        // NOT exist for our particular directed graph. Hence the path is
        // empty and the result must be null.
        System.out.println("Shortest path from c to a:");
        ShortestPathAlgorithm.SingleSourcePaths<String, DefaultEdge> cPaths = dijkstraAlg.getPaths("c");
        System.out.println(cPaths.getPath("a"));
    }

    @Test
    public void jsonExporter() {
        JSONExporter<String, DefaultEdge> exporter = new JSONExporter<>(v -> String.valueOf(v));

        exporter.setEdgeIdProvider(new IntegerIdProvider<>(1));
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        exporter.exportGraph(graph, os);
        String res = new String(os.toByteArray(), UTF_8);
        System.out.println(res);
    }

    @Test
    public void jsoinImporter() {
        // @formatter:off
        String input = "{\n"
                + "  \"nodes\": [\n"
                + "  { \"id\":\"1\" },\n"
                + "  { \"id\":\"2\" },\n"
                + "  { \"id\":\"3\" },\n"
                + "  { \"id\":\"4\" }\n"
                + "  ],\n"
                + "  \"edges\": [\n"
                + "  { \"source\":\"1\", \"target\":\"2\" },\n"
                + "  { \"source\":\"1\", \"target\":\"3\" }\n"
                + "  ]\n"
                + "}";
        // @formatter:on
        Graph<String,
                DefaultEdge> g = GraphTypeBuilder
                .undirected().allowingMultipleEdges(true).allowingSelfLoops(true)
                .vertexSupplier(SupplierUtil.createStringSupplier(1))
                .edgeSupplier(SupplierUtil.DEFAULT_EDGE_SUPPLIER).buildGraph();

        JSONImporter<String, DefaultEdge> importer = new JSONImporter<>();
        importer.importGraph(g, new StringReader(input));

        assertEquals(4, g.vertexSet().size());
        assertEquals(2, g.edgeSet().size());
        assertTrue(g.containsVertex("1"));
        assertTrue(g.containsVertex("2"));
        assertTrue(g.containsVertex("3"));
        assertTrue(g.containsVertex("4"));
        assertTrue(g.containsEdge("1", "2"));
        assertTrue(g.containsEdge("1", "3"));
    }

    /**
     * 测试DAG的迭代器
     * 简单完成任务的引擎部分
     */
    @Test
    public void testIterator() {
        DirectedAcyclicGraph<String, DefaultEdge> dag = new DirectedAcyclicGraph<>(DefaultEdge.class);
        dag.addVertex("a");
        dag.addVertex("b");
        dag.addVertex("c");
        dag.addVertex("d");
        dag.addVertex("e");
        dag.addEdge("a", "b");
        dag.addEdge("b", "d");
        dag.addEdge("c", "e");
        dag.addEdge("d", "c");
        Iterator<String> dagIter = dag.iterator();
        while (dagIter.hasNext()) {
            System.out.print(dagIter.next());
            System.out.print("->");
        }
    }


}
