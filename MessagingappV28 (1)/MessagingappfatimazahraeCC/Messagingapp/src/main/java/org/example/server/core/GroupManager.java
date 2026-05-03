package org.example.server.core;

import org.example.model.Group;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GroupManager {

    private final Map<String, Group> groups = new ConcurrentHashMap<>();

    public Group createGroup(String name, String admin) {
        String id = UUID.randomUUID().toString();
        Group  g  = new Group(id, name, admin);
        groups.put(id, g);
        return g;
    }

    public Group getGroup(String id)       { return groups.get(id); }
    public boolean exists(String id)       { return groups.containsKey(id); }
    public void    remove(String id)       { groups.remove(id); }
    public Collection<Group> getAll()      { return groups.values(); }
}