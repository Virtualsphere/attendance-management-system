package com.virtualsphere.attendance.backend.controller;

import com.virtualsphere.attendance.backend.dto.DoorInfo;
import com.virtualsphere.attendance.backend.service.DoorService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The door reader's URL and live status. Admin only (SecurityConfig), because the URL holds the secret token. */
@RestController
@RequestMapping("/api/door")
@RequiredArgsConstructor
public class DoorController {

    private final DoorService doorService;

    @Value("${server.port}")
    private int port;

    @GetMapping
    public DoorInfo info() {
        return new DoorInfo("/ingest/" + doorService.token(), port, lanAddresses(), doorService.status(),
                doorService.recentReads());
    }

    /** Replaces the URL, e.g. after it became known to somebody else. The reader must then be set up again. */
    @PostMapping("/new-url")
    public DoorInfo newUrl() {
        doorService.renewToken();
        return info();
    }

    /** Private IPv4 addresses the reader could reach this computer at, without virtual adapters. */
    private static List<String> lanAddresses() {
        List<String> addresses = new ArrayList<>();
        try {
            for (NetworkInterface nic : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                String name = String.valueOf(nic.getDisplayName()).toLowerCase();
                if (!nic.isUp() || nic.isLoopback() || nic.isVirtual()
                        || name.matches(".*(virtual|vethernet|hyper-v|wsl|docker|vmware|vpn|tap-).*")) {
                    continue;
                }
                for (InetAddress address : Collections.list(nic.getInetAddresses())) {
                    if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                        addresses.add(address.getHostAddress());
                    }
                }
            }
        } catch (SocketException e) {
            // the desktop app then asks the user to fill in the address
        }
        return addresses;
    }
}
