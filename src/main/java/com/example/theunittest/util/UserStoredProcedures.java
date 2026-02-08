package com.example.theunittest.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserStoredProcedures {

    public static String findUserNameByEmail(Connection conn, String email) throws SQLException {
        PreparedStatement ps = conn.prepareStatement("SELECT name FROM users WHERE email = ?");
        ps.setString(1, email);
        ResultSet rs = ps.executeQuery();
        return rs.next() ? rs.getString(1) : null;
    }

    public static int countUsersByNamePrefix(Connection conn, String prefix) throws SQLException {
        PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM users WHERE name LIKE ?");
        ps.setString(1, prefix + "%");
        ResultSet rs = ps.executeQuery();
        rs.next();
        return rs.getInt(1);
    }
}
