/* hjUDPproxy, 20/Mar/18
 *
 * This is a very simple (transparent) UDP proxy
 * The proxy can listening on a remote source (server) UDP sender
 * and transparently forward received datagram packets in the
 * delivering endpoint
 *
 * Possible Remote listening endpoints:
 *    Unicast IP address and port: configurable in the file config.properties
 *    Multicast IP address and port: configurable in the code
 *
 * Possible local listening endpoints:
 *    Unicast IP address and port
 *    Multicast IP address and port
 *       Both configurable in the file config.properties
 */

package UDP_Proxy;

import utils.CryptoTools;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Arrays;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

public class hjUDPproxy {

    public static void main(String[] args) throws Exception {
        InputStream inputStream = new FileInputStream("UDP_Proxy/config.properties");
        Properties properties = new Properties();
        properties.load(inputStream);

        String remote = properties.getProperty("remote");
        String destinations = properties.getProperty("localDelivery");

        SocketAddress inSocketAddress = parseSocketAddress(remote);
        Set<SocketAddress> outSocketAddressSet = Arrays.stream(destinations.split(","))
                .map(hjUDPproxy::parseSocketAddress)
                .collect(Collectors.toSet());

        DatagramSocket inSocket = new DatagramSocket(inSocketAddress);
        DatagramSocket outSocket = new DatagramSocket();
        byte[] buffer = new byte[8 * 1024]; // Slightly larger buffer for headers/IVs

        while (true) {
            DatagramPacket inPacket = new DatagramPacket(buffer, buffer.length);
            inSocket.receive(inPacket);

            byte[] encryptedFrame = new byte[inPacket.getLength()];
            System.arraycopy(inPacket.getData(), inPacket.getOffset(), encryptedFrame, 0, inPacket.getLength());

            byte[] decryptedFrame = CryptoTools.decrypt(encryptedFrame);

            for (SocketAddress outSocketAddress : outSocketAddressSet) {
                outSocket.send(new DatagramPacket(decryptedFrame, decryptedFrame.length, outSocketAddress));
            }

            System.out.print(".");
        }
    }

    private static InetSocketAddress parseSocketAddress(String socketAddress) {
        String[] split = socketAddress.split(":");
        return new InetSocketAddress(split[0], Integer.parseInt(split[1]));
    }
}