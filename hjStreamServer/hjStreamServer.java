/*
* hjStreamServer.java 
* Streaming server: streams video frames in UDP packets
* for clients to play in real time the transmitted movies
*/

import java.io.*;
import java.net.*;

public class hjStreamServer {

	public static void main(String []args ) throws Exception {

		if (args.length != 3) {
			System.out.println("Usage: hjStreamServer <movie> <ip-multicast-address> <port>");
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
		// You can read frame by frame to transmit ...
		// But you must follow the "real-time" encoding conditions

		// OK let's do it !

		int size;
		int totalSize = 0;
		int frameCounter = 0;
		long timestamp;
		long t0 = System.nanoTime(); // Ref. time
		long q0 = 0; // Ref. time in the stream

		while (inputStream.available() > 0) {
		    size = inputStream.readShort(); // size of the frame
		    totalSize += size;

		    timestamp = inputStream.readLong();  // timestamp of the frame
			if (frameCounter == 0)
				q0 = timestamp; // ref. time in the stream
			frameCounter += 1;
			inputStream.readFully(buff, 0, size);
			packageToSend.setData(buff, 0, size);
			packageToSend.setSocketAddress(addr);

			long t = System.nanoTime(); // what time is it?

			// Decision about the right time to transmit
			Thread.sleep(Math.max(0, ((timestamp - q0) - (t - t0)) / 1000000));
		   
			// Send datagram (udp packet) w/ payload frame
			// Frames sent in clear (no encryption)

			socket.send(packageToSend);

			// Just for awareness ... (debug)
			System.out.print(":");
		}

		long tend = System.nanoTime(); // "The end" time 
		System.out.println();
		System.out.println("DONE! all frames sent: "+ frameCounter);

		long duration = (tend-t0) / 1000000000;
		System.out.println("Movie duration " + duration + " socket");
		System.out.println("Throughput " + frameCounter / duration + " fps");
		System.out.println("Throughput "+ (8 * (totalSize) / duration) / 1000 + " Kbps");

	}
}



