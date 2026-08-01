package com.example.dish.memory.graph;
import java.util.*; import java.util.concurrent.ConcurrentHashMap;
public class InMemoryGraphStore implements GraphStorePort {
 private final Map<String,Node> nodes=new ConcurrentHashMap<>(); private final Map<String,Edge> edges=new ConcurrentHashMap<>(); private final Map<String,Asset> assets=new ConcurrentHashMap<>();
 public Node node(String t,String id){return nodes.get(key(t,id));} public Edge edge(String t,String id){return edges.get(key(t,id));} public Asset asset(String t,String id){return assets.get(key(t,id));}
 public void save(Node n){nodes.put(key(n.tenant(),n.id()),n);} public void save(Edge e){edges.put(key(e.tenant(),e.id()),e);} public void save(Asset a){assets.put(key(a.tenant(),a.id()),a);}
 public List<Edge> outgoing(String t,String id){return edges.values().stream().filter(e->e.tenant().equals(t)&&e.from().equals(id)).toList();}
 public List<Node> searchNodes(String t,String q,int limit){String term=q==null?"":q.toLowerCase();return nodes.values().stream().filter(n->n.tenant().equals(t)&&term.contains(n.name().toLowerCase())).limit(limit).toList();}
 public void delete(String t,String type,String id){if("NODE".equals(type)){nodes.remove(key(t,id));edges.entrySet().removeIf(x->x.getValue().tenant().equals(t)&&(x.getValue().from().equals(id)||x.getValue().to().equals(id)));assets.entrySet().removeIf(x->x.getValue().tenant().equals(t)&&x.getValue().nodeId().equals(id));}else if("EDGE".equals(type))edges.remove(key(t,id));else if("ASSET".equals(type))assets.remove(key(t,id));}
 private String key(String t,String id){return t+"::"+id;}
}
