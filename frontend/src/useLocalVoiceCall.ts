import { useEffect, useRef, useState } from "react";
import type { RefObject } from "react";

function waitForIceGathering(peer: RTCPeerConnection): Promise<void> {
    return new Promise((resolve, reject) => {
        const timeout = window.setTimeout(() => {
            cleanup();
            reject(new Error("Timed out gathering TURN candidates."));
        }, 20_000);

        function cleanup() {
            window.clearTimeout(timeout);
            peer.removeEventListener("icegatheringstatechange", check);
            peer.removeEventListener("signalingstatechange", check);
        }

        function check() {
            if (peer.signalingState === "closed") {
                cleanup();
                reject(new Error("Call closed."));
            } else if (peer.iceGatheringState === "complete") {
                cleanup();
                resolve();
            }
        }

        peer.addEventListener("icegatheringstatechange", check);
        peer.addEventListener("signalingstatechange", check);
        check();
    });
}

function readMessage(text: string): RTCSessionDescriptionInit {
    try {
        const message = JSON.parse(text);
        if (
            (message?.type === "offer" || message?.type === "answer") &&
            typeof message.sdp === "string"
        ) {
            return { type: message.type, sdp: message.sdp };
        }
    } catch {
        // Invalid JSON gets the same message as an incomplete offer or answer.
    }

    throw new Error("Paste the entire offer or answer from the other player.");
}

export function useLocalVoiceCall(
    streamRef: RefObject<MediaStream | null>,
) {
    const peerRef = useRef<RTCPeerConnection | null>(null);
    const remoteAudioRef = useRef<HTMLAudioElement>(null);

    const [outgoing, setOutgoing] = useState("");
    const [status, setStatus] = useState("");
    const [callError, setCallError] = useState("");

    useEffect(() => {
        return () => {
            const peer = peerRef.current;
            peerRef.current = null;
            peer?.close();
        };
    }, []);

    function closeCall() {
        const peer = peerRef.current;
        peerRef.current = null;
        peer?.close();

        if (remoteAudioRef.current) {
            remoteAudioRef.current.srcObject = null;
        }

        setOutgoing("");
        setStatus("");
        setCallError("");
    }

    function createPeer(): RTCPeerConnection {
        const stream = streamRef.current;
        if (!stream) throw new Error("Join voice chat first.");
        if (peerRef.current) throw new Error("Leave and rejoin to start a new call.");

        const host = import.meta.env.VITE_TURN_HOST;
        const username = import.meta.env.VITE_TURN_USERNAME;
        const credential = import.meta.env.VITE_TURN_PASSWORD;

        if (!host || !username || !credential) {
            throw new Error("Check the TURN settings in .env.local and restart Vite.");
        }

        const peer = new RTCPeerConnection({
            iceServers: [{
                urls: [
                    `turn:${host}:3478?transport=udp`,
                    `turn:${host}:3478?transport=tcp`,
                ],
                username,
                credential,
            }],
            iceTransportPolicy: "relay",
        });

        peerRef.current = peer;
        peer.onicecandidateerror = (event) => {
            console.warn("ICE error", event.url, event.errorCode, event.errorText);
        };

        for (const track of stream.getAudioTracks()) {
            peer.addTrack(track, stream);
        }

        peer.ontrack = (event) => {
            if (peerRef.current === peer && remoteAudioRef.current) {
                remoteAudioRef.current.srcObject = event.streams[0];
            }
        };

        peer.onconnectionstatechange = () => {
            if (peerRef.current === peer) setStatus(peer.connectionState);
        };

        return peer;
    }

    async function prepareOutgoing(peer: RTCPeerConnection) {
        setStatus("Getting a relay address from TURN…");
        await peer.setLocalDescription();

        await new Promise<void>((resolve, reject) => {
            const timeout = window.setTimeout(() => {
                cleanup();
                reject(new Error("No usable TURN relay address appeared within 20 seconds."));
            }, 20_000);

            function cleanup() {
                window.clearTimeout(timeout);
                peer.removeEventListener("icecandidate", check);
                peer.removeEventListener("icegatheringstatechange", check);
                peer.removeEventListener("signalingstatechange", check);
            }

            function check() {
                if (peerRef.current !== peer || peer.signalingState === "closed") {
                    cleanup();
                    resolve();
                    return;
                }

                // Read the current description each time because ICE adds candidates to it.
                const description = peer.localDescription;

                if (description?.sdp.includes(" typ relay")) {
                    cleanup();
                    setOutgoing(JSON.stringify(description.toJSON()));
                    setStatus(`Send the ${description.type} to the other player.`);
                    resolve();
                    return;
                }

                if (peer.iceGatheringState === "complete") {
                    cleanup();
                    reject(new Error("ICE gathering finished without a TURN relay address."));
                }
            }

            peer.addEventListener("icecandidate", check);
            peer.addEventListener("icegatheringstatechange", check);
            peer.addEventListener("signalingstatechange", check);
            check();
        });
    }

    async function handleSignal(action: "create" | "apply", text = "") {
        setCallError("");
        let peer: RTCPeerConnection | undefined;

        try {
            if (action === "create") {
                peer = createPeer();
                await prepareOutgoing(peer);
                return;
            }

            const message = readMessage(text);

            if (message.type === "offer") {
                peer = createPeer();
                await peer.setRemoteDescription(message);
                await prepareOutgoing(peer);
                return;
            }

            const caller = peerRef.current;
            if (!caller || caller.signalingState !== "have-local-offer") {
                throw new Error("Apply the answer in the browser that created the offer.");
            }

            await caller.setRemoteDescription(message);
        } catch (error) {
            // Ignore an operation that finished after the user left the call.
            if (peer && peerRef.current !== peer) return;
            if (peer) closeCall();
            setCallError(error instanceof Error ? error.message : "Call setup failed.");
        }
    }

    return {
        remoteAudioRef,
        outgoing,
        status,
        callError,
        createOffer: () => handleSignal("create"),
        applyMessage: (text: string) => handleSignal("apply", text),
        closeCall,
    };
}