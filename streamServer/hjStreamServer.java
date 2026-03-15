/*
 * hjStreamServer.java
 * Streaming server: streams video frames in UDP packets
 * for clients to play in real time the transmitted movies
 */

package streamServer;

import java.io.*;
import java.net.*;
import static utils.CryptoTools.encrypt;

public class hjStreamServer {

	public static void main(String []args ) throws Exception {

		if (args.length != 3) {
			System.out.println("Usage: streamServer.hjStreamServer <movie> <ip-multicast-address> <port>");
			System.exit(-1);
		}

		DataInputStream inputStream = new DataInputStream(new FileInputStream(args[0]));
		byte[] buff = new byte[4096];

		DatagramSocket socket = new DatagramSocket();
		InetSocketAddress addr = new InetSocketAddress(args[1], Integer.parseInt(args[2]));
		DatagramPacket packageToSend = new DatagramPacket(buff, buff.length, addr);

		// Movies are encoded in .dat files, where each
		// frame is encoded in a real-time sequence of MP4 frames
		// Somewhat an FFMPEG4 playing scheme ... Don't worry

		// Each frame has:
		// Short size || Long Timestamp (when frame should be played) || byte[] EncodedMP4Frame

		int size;
		int totalSize = 0;
		int frameCounter = 0;
		long timestamp;
		long t0 = System.nanoTime();
		long q0 = 0;

		while (inputStream.available() > 0) {
			size = inputStream.readShort(); // size of the frame
			totalSize += size;

			timestamp = inputStream.readLong(); // timestamp of the frame
			if (frameCounter == 0)
				q0 = timestamp; // ref. time in the stream

			byte[] frameData = new byte[size];
			inputStream.readFully(frameData);

			//encrypt frameData
			byte[] encryptedData = encrypt(frameData, frameCounter);

			packageToSend.setData(encryptedData);
			packageToSend.setLength(encryptedData.length);
			packageToSend.setSocketAddress(addr);

			long t = System.nanoTime(); // what time is it?

			Thread.sleep(Math.max(0, ((timestamp - q0) - (t - t0)) / 1000000));

			// Send datagram (udp packet) w/ payload frame
			socket.send(packageToSend);

			frameCounter += 1;
			System.out.print(":");
		}

		long tend = System.nanoTime(); // "The end" time
		System.out.println();
		System.out.println("DONE! all frames sent: "+ frameCounter);

		long duration = (tend-t0) / 1000000000;
		if (duration > 0) {
			System.out.println("Movie duration " + duration + " s");
			System.out.println("Throughput " + frameCounter / duration + " fps");
			System.out.println("Throughput "+ (8 * (totalSize) / duration) / 1000 + " Kbps");
		}
	}
}