package com.hidefinition.treatymanager.managers;

import com.hidefinition.treatymanager.TreatyManagerPlugin;
import com.hidefinition.treatymanager.models.Coalition;
import com.hidefinition.treatymanager.models.Treaty;

import java.io.File;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class DatabaseManager {
    
    private final TreatyManagerPlugin plugin;
    private Connection connection;
    private final String databasePath;
    
    public DatabaseManager(TreatyManagerPlugin plugin) {
        this.plugin = plugin;
        this.databasePath = new File(plugin.getDataFolder(), "treatymanager.db").getAbsolutePath();
        initializeDatabase();
    }
    
    private void initializeDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
            
            plugin.getLogger().info("SQLite database connected: " + databasePath);
            
            createTables();
            
        } catch (ClassNotFoundException | SQLException e) {
            plugin.getLogger().severe("Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void createTables() throws SQLException {
        
        // Coalitions table
        String coalitionsTable = """
            CREATE TABLE IF NOT EXISTS coalitions (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT,
                leader TEXT NOT NULL,
                tag TEXT,
                is_public INTEGER DEFAULT 1,
                created_date TEXT NOT NULL
            )
        """;
        
        // Coalition members table
        String membersTable = """
            CREATE TABLE IF NOT EXISTS coalition_members (
                coalition_id TEXT NOT NULL,
                player_uuid TEXT NOT NULL,
                role TEXT DEFAULT 'MEMBER',
                PRIMARY KEY (coalition_id, player_uuid),
                FOREIGN KEY (coalition_id) REFERENCES coalitions(id) ON DELETE CASCADE
            )
        """;
        
        // Coalition conditions table
        String conditionsTable = """
            CREATE TABLE IF NOT EXISTS coalition_conditions (
                coalition_id TEXT NOT NULL,
                condition_name TEXT NOT NULL,
                PRIMARY KEY (coalition_id, condition_name),
                FOREIGN KEY (coalition_id) REFERENCES coalitions(id) ON DELETE CASCADE
            )
        """;
        
        // Coalition allies table
        String alliesTable = """
            CREATE TABLE IF NOT EXISTS coalition_allies (
                coalition_id TEXT NOT NULL,
                ally_id TEXT NOT NULL,
                PRIMARY KEY (coalition_id, ally_id),
                FOREIGN KEY (coalition_id) REFERENCES coalitions(id) ON DELETE CASCADE,
                FOREIGN KEY (ally_id) REFERENCES coalitions(id) ON DELETE CASCADE
            )
        """;
        
        // Treaties table
        String treatiesTable = """
            CREATE TABLE IF NOT EXISTS treaties (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT,
                proposer_coalition_id TEXT NOT NULL,
                target_coalition_id TEXT NOT NULL,
                proposed_by TEXT NOT NULL,
                accepted_by TEXT,
                proposed_date TEXT NOT NULL,
                accepted_date TEXT,
                expiry_date TEXT,
                type TEXT NOT NULL,
                status TEXT NOT NULL,
                FOREIGN KEY (proposer_coalition_id) REFERENCES coalitions(id) ON DELETE CASCADE,
                FOREIGN KEY (target_coalition_id) REFERENCES coalitions(id) ON DELETE CASCADE
            )
        """;
        
        // Treaty terms table
        String termsTable = """
            CREATE TABLE IF NOT EXISTS treaty_terms (
                treaty_id TEXT NOT NULL,
                term TEXT NOT NULL,
                FOREIGN KEY (treaty_id) REFERENCES treaties(id) ON DELETE CASCADE
            )
        """;
        
        // Treaty conditions table
        String treatyConditionsTable = """
            CREATE TABLE IF NOT EXISTS treaty_conditions (
                treaty_id TEXT NOT NULL,
                condition_key TEXT NOT NULL,
                condition_value TEXT NOT NULL,
                PRIMARY KEY (treaty_id, condition_key),
                FOREIGN KEY (treaty_id) REFERENCES treaties(id) ON DELETE CASCADE
            )
        """;
        
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(coalitionsTable);
            stmt.execute(membersTable);
            stmt.execute(conditionsTable);
            stmt.execute(alliesTable);
            stmt.execute(treatiesTable);
            stmt.execute(termsTable);
            stmt.execute(treatyConditionsTable);
            
            plugin.getLogger().info("Database tables created successfully");
        }
    }
    
    // Coalition operations
    public CompletableFuture<Void> saveCoalition(Coalition coalition) {
        return CompletableFuture.runAsync(() -> {
            try {
                // Save coalition main data
                String coalitionSql = """
                    INSERT OR REPLACE INTO coalitions 
                    (id, name, description, leader, tag, is_public, created_date) 
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
                
                try (PreparedStatement stmt = connection.prepareStatement(coalitionSql)) {
                    stmt.setString(1, coalition.getId());
                    stmt.setString(2, coalition.getName());
                    stmt.setString(3, coalition.getDescription());
                    stmt.setString(4, coalition.getLeader().toString());
                    stmt.setString(5, coalition.getTag());
                    stmt.setInt(6, coalition.isPublic() ? 1 : 0);
                    stmt.setString(7, coalition.getCreatedDate().toString());
                    stmt.executeUpdate();
                }
                
                // Clear and save members
                clearCoalitionMembers(coalition.getId());
                saveCoalitionMembers(coalition);
                
                // Clear and save conditions
                clearCoalitionConditions(coalition.getId());
                saveCoalitionConditions(coalition);
                
                // Clear and save allies
                clearCoalitionAllies(coalition.getId());
                saveCoalitionAllies(coalition);
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to save coalition " + coalition.getId() + ": " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    private void clearCoalitionMembers(String coalitionId) throws SQLException {
        String sql = "DELETE FROM coalition_members WHERE coalition_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, coalitionId);
            stmt.executeUpdate();
        }
    }
    
    private void saveCoalitionMembers(Coalition coalition) throws SQLException {
        String sql = "INSERT INTO coalition_members (coalition_id, player_uuid, role) VALUES (?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            
            // Save leader
            stmt.setString(1, coalition.getId());
            stmt.setString(2, coalition.getLeader().toString());
            stmt.setString(3, "LEADER");
            stmt.executeUpdate();
            
            // Save moderators
            for (UUID moderator : coalition.getModerators()) {
                if (!moderator.equals(coalition.getLeader())) {
                    stmt.setString(1, coalition.getId());
                    stmt.setString(2, moderator.toString());
                    stmt.setString(3, "MODERATOR");
                    stmt.executeUpdate();
                }
            }
            
            // Save members
            for (UUID member : coalition.getMembers()) {
                if (!member.equals(coalition.getLeader()) && !coalition.getModerators().contains(member)) {
                    stmt.setString(1, coalition.getId());
                    stmt.setString(2, member.toString());
                    stmt.setString(3, "MEMBER");
                    stmt.executeUpdate();
                }
            }
        }
    }
    
    private void clearCoalitionConditions(String coalitionId) throws SQLException {
        String sql = "DELETE FROM coalition_conditions WHERE coalition_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, coalitionId);
            stmt.executeUpdate();
        }
    }
    
    private void saveCoalitionConditions(Coalition coalition) throws SQLException {
        String sql = "INSERT INTO coalition_conditions (coalition_id, condition_name) VALUES (?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (String condition : coalition.getConditions()) {
                stmt.setString(1, coalition.getId());
                stmt.setString(2, condition);
                stmt.executeUpdate();
            }
        }
    }
    
    private void clearCoalitionAllies(String coalitionId) throws SQLException {
        String sql = "DELETE FROM coalition_allies WHERE coalition_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, coalitionId);
            stmt.executeUpdate();
        }
    }
    
    private void saveCoalitionAllies(Coalition coalition) throws SQLException {
        String sql = "INSERT INTO coalition_allies (coalition_id, ally_id) VALUES (?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (String allyId : coalition.getAlliedCoalitions()) {
                stmt.setString(1, coalition.getId());
                stmt.setString(2, allyId);
                stmt.executeUpdate();
            }
        }
    }
    
    public CompletableFuture<Map<String, Coalition>> loadAllCoalitions() {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, Coalition> coalitions = new HashMap<>();
            
            try {
                String sql = "SELECT * FROM coalitions";
                try (PreparedStatement stmt = connection.prepareStatement(sql);
                     ResultSet rs = stmt.executeQuery()) {
                    
                    while (rs.next()) {
                        Coalition coalition = buildCoalitionFromResultSet(rs);
                        if (coalition != null) {
                            coalitions.put(coalition.getId(), coalition);
                        }
                    }
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to load coalitions: " + e.getMessage());
                e.printStackTrace();
            }
            
            return coalitions;
        });
    }
    
    private Coalition buildCoalitionFromResultSet(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        String name = rs.getString("name");
        String description = rs.getString("description");
        UUID leader = UUID.fromString(rs.getString("leader"));
        String tag = rs.getString("tag");
        boolean isPublic = rs.getInt("is_public") == 1;
        LocalDateTime createdDate = LocalDateTime.parse(rs.getString("created_date"));
        
        // Create coalition data map for constructor
        Map<String, Object> coalitionData = new HashMap<>();
        coalitionData.put("id", id);
        coalitionData.put("name", name);
        coalitionData.put("description", description);
        coalitionData.put("leader", leader.toString());
        coalitionData.put("tag", tag);
        coalitionData.put("isPublic", isPublic);
        coalitionData.put("createdDate", createdDate.toString());
        
        // Load members
        List<String> membersList = new ArrayList<>();
        List<String> moderatorsList = new ArrayList<>();
        
        String membersSql = "SELECT player_uuid, role FROM coalition_members WHERE coalition_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(membersSql)) {
            stmt.setString(1, id);
            try (ResultSet membersRs = stmt.executeQuery()) {
                while (membersRs.next()) {
                    String uuid = membersRs.getString("player_uuid");
                    String role = membersRs.getString("role");
                    
                    membersList.add(uuid);
                    if ("MODERATOR".equals(role)) {
                        moderatorsList.add(uuid);
                    }
                }
            }
        }
        
        coalitionData.put("members", membersList);
        coalitionData.put("moderators", moderatorsList);
        
        // Load conditions
        List<String> conditionsList = new ArrayList<>();
        String conditionsSql = "SELECT condition_name FROM coalition_conditions WHERE coalition_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(conditionsSql)) {
            stmt.setString(1, id);
            try (ResultSet conditionsRs = stmt.executeQuery()) {
                while (conditionsRs.next()) {
                    conditionsList.add(conditionsRs.getString("condition_name"));
                }
            }
        }
        
        coalitionData.put("conditions", conditionsList);
        
        // Load allies
        List<String> alliesList = new ArrayList<>();
        String alliesSql = "SELECT ally_id FROM coalition_allies WHERE coalition_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(alliesSql)) {
            stmt.setString(1, id);
            try (ResultSet alliesRs = stmt.executeQuery()) {
                while (alliesRs.next()) {
                    alliesList.add(alliesRs.getString("ally_id"));
                }
            }
        }
        
        coalitionData.put("alliedCoalitions", alliesList);
        
        return new Coalition(coalitionData);
    }
    
    // Treaty operations
    public CompletableFuture<Void> saveTreaty(Treaty treaty) {
        return CompletableFuture.runAsync(() -> {
            try {
                // Save treaty main data
                String treatySql = """
                    INSERT OR REPLACE INTO treaties 
                    (id, name, description, proposer_coalition_id, target_coalition_id, 
                     proposed_by, accepted_by, proposed_date, accepted_date, expiry_date, type, status) 
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
                
                try (PreparedStatement stmt = connection.prepareStatement(treatySql)) {
                    stmt.setString(1, treaty.getId());
                    stmt.setString(2, treaty.getName());
                    stmt.setString(3, treaty.getDescription());
                    stmt.setString(4, treaty.getProposerCoalitionId());
                    stmt.setString(5, treaty.getTargetCoalitionId());
                    stmt.setString(6, treaty.getProposedBy().toString());
                    stmt.setString(7, treaty.getAcceptedBy() != null ? treaty.getAcceptedBy().toString() : null);
                    stmt.setString(8, treaty.getProposedDate().toString());
                    stmt.setString(9, treaty.getAcceptedDate() != null ? treaty.getAcceptedDate().toString() : null);
                    stmt.setString(10, treaty.getExpiryDate() != null ? treaty.getExpiryDate().toString() : null);
                    stmt.setString(11, treaty.getType().name());
                    stmt.setString(12, treaty.getStatus().name());
                    stmt.executeUpdate();
                }
                
                // Clear and save terms
                clearTreatyTerms(treaty.getId());
                saveTreatyTerms(treaty);
                
                // Clear and save conditions
                clearTreatyConditions(treaty.getId());
                saveTreatyConditions(treaty);
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to save treaty " + treaty.getId() + ": " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    private void clearTreatyTerms(String treatyId) throws SQLException {
        String sql = "DELETE FROM treaty_terms WHERE treaty_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, treatyId);
            stmt.executeUpdate();
        }
    }
    
    private void saveTreatyTerms(Treaty treaty) throws SQLException {
        String sql = "INSERT INTO treaty_terms (treaty_id, term) VALUES (?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (String term : treaty.getTerms()) {
                stmt.setString(1, treaty.getId());
                stmt.setString(2, term);
                stmt.executeUpdate();
            }
        }
    }
    
    private void clearTreatyConditions(String treatyId) throws SQLException {
        String sql = "DELETE FROM treaty_conditions WHERE treaty_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, treatyId);
            stmt.executeUpdate();
        }
    }
    
    private void saveTreatyConditions(Treaty treaty) throws SQLException {
        String sql = "INSERT INTO treaty_conditions (treaty_id, condition_key, condition_value) VALUES (?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (Map.Entry<String, Object> entry : treaty.getConditions().entrySet()) {
                stmt.setString(1, treaty.getId());
                stmt.setString(2, entry.getKey());
                stmt.setString(3, entry.getValue().toString());
                stmt.executeUpdate();
            }
        }
    }
    
    public CompletableFuture<Map<String, Treaty>> loadAllTreaties() {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, Treaty> treaties = new HashMap<>();
            
            try {
                String sql = "SELECT * FROM treaties";
                try (PreparedStatement stmt = connection.prepareStatement(sql);
                     ResultSet rs = stmt.executeQuery()) {
                    
                    while (rs.next()) {
                        Treaty treaty = buildTreatyFromResultSet(rs);
                        if (treaty != null) {
                            treaties.put(treaty.getId(), treaty);
                        }
                    }
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to load treaties: " + e.getMessage());
                e.printStackTrace();
            }
            
            return treaties;
        });
    }
    
    private Treaty buildTreatyFromResultSet(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        String name = rs.getString("name");
        String description = rs.getString("description");
        String proposerCoalitionId = rs.getString("proposer_coalition_id");
        String targetCoalitionId = rs.getString("target_coalition_id");
        UUID proposedBy = UUID.fromString(rs.getString("proposed_by"));
        String acceptedByStr = rs.getString("accepted_by");
        UUID acceptedBy = acceptedByStr != null ? UUID.fromString(acceptedByStr) : null;
        LocalDateTime proposedDate = LocalDateTime.parse(rs.getString("proposed_date"));
        String acceptedDateStr = rs.getString("accepted_date");
        LocalDateTime acceptedDate = acceptedDateStr != null ? LocalDateTime.parse(acceptedDateStr) : null;
        String expiryDateStr = rs.getString("expiry_date");
        LocalDateTime expiryDate = expiryDateStr != null ? LocalDateTime.parse(expiryDateStr) : null;
        String type = rs.getString("type");
        String status = rs.getString("status");
        
        // Create treaty data map for constructor
        Map<String, Object> treatyData = new HashMap<>();
        treatyData.put("id", id);
        treatyData.put("name", name);
        treatyData.put("description", description);
        treatyData.put("proposerCoalitionId", proposerCoalitionId);
        treatyData.put("targetCoalitionId", targetCoalitionId);
        treatyData.put("proposedBy", proposedBy.toString());
        treatyData.put("proposedDate", proposedDate.toString());
        treatyData.put("type", type);
        treatyData.put("status", status);
        
        if (acceptedBy != null) {
            treatyData.put("acceptedBy", acceptedBy.toString());
        }
        if (acceptedDate != null) {
            treatyData.put("acceptedDate", acceptedDate.toString());
        }
        if (expiryDate != null) {
            treatyData.put("expiryDate", expiryDate.toString());
        }
        
        // Load terms
        List<String> termsList = new ArrayList<>();
        String termsSql = "SELECT term FROM treaty_terms WHERE treaty_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(termsSql)) {
            stmt.setString(1, id);
            try (ResultSet termsRs = stmt.executeQuery()) {
                while (termsRs.next()) {
                    termsList.add(termsRs.getString("term"));
                }
            }
        }
        treatyData.put("terms", termsList);
        
        // Load conditions
        Map<String, Object> conditionsMap = new HashMap<>();
        String conditionsSql = "SELECT condition_key, condition_value FROM treaty_conditions WHERE treaty_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(conditionsSql)) {
            stmt.setString(1, id);
            try (ResultSet conditionsRs = stmt.executeQuery()) {
                while (conditionsRs.next()) {
                    String key = conditionsRs.getString("condition_key");
                    String value = conditionsRs.getString("condition_value");
                    
                    // Try to parse boolean values
                    if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
                        conditionsMap.put(key, Boolean.parseBoolean(value));
                    } else {
                        conditionsMap.put(key, value);
                    }
                }
            }
        }
        treatyData.put("conditions", conditionsMap);
        
        return new Treaty(treatyData);
    }
    
    public CompletableFuture<Void> deleteCoalition(String coalitionId) {
        return CompletableFuture.runAsync(() -> {
            try {
                String sql = "DELETE FROM coalitions WHERE id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                    stmt.setString(1, coalitionId);
                    stmt.executeUpdate();
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to delete coalition " + coalitionId + ": " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    public CompletableFuture<Void> deleteTreaty(String treatyId) {
        return CompletableFuture.runAsync(() -> {
            try {
                String sql = "DELETE FROM treaties WHERE id = ?";
                try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                    stmt.setString(1, treatyId);
                    stmt.executeUpdate();
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to delete treaty " + treatyId + ": " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                plugin.getLogger().info("Database connection closed");
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to close database connection: " + e.getMessage());
        }
    }
}