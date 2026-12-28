package com.mlconf.adapters.in.web.guard;

import jakarta.servlet.http.HttpServletRequest;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.HexFormat;

/** Who is asking, as far as the network tells. */
public final class Visitor {

    static final String SUSPICIOUS = Visitor.class.getName() + ".suspicious";

    private Visitor() {
    }

    /** nginx replaces the forwarded address, so a visitor can't pretend to be someone else. */
    public static String address(HttpServletRequest request) {
        String address = request.getRemoteAddr();
        if (!address.contains(":")) {
            return address;
        }
        try {
            // One IPv6 customer usually owns a whole /64, so the last half says nothing about who it is.
            byte[] network = Arrays.copyOf(InetAddress.getByName(address).getAddress(), 8);
            return "v6-" + HexFormat.of().formatHex(network);
        } catch (UnknownHostException ex) {
            return address;
        }
    }

    /** Marks a request that no person would make. Enough of them block the visitor. */
    public static void suspect(HttpServletRequest request) {
        request.setAttribute(SUSPICIOUS, true);
    }
}
