import { useEffect, useRef, useState } from "react";
import { useLocalVoiceCall } from "./useLocalVoiceCall";

type MicStatus = "idle" | "requesting" | "active" | "muted";

export default function App() {
    const streamRef = useRef<MediaStream | null>(null);
    const mountedRef = useRef(true);

    const [micStatus, setMicStatus] = useState<MicStatus>("idle");
    const [micError, setMicError] = useState("");
    const [incoming, setIncoming] = useState("");

    const call = useLocalVoiceCall(streamRef);
    const micOpen = micStatus === "active" || micStatus === "muted";

    useEffect(() => {
        mountedRef.current = true;

        return () => {
            mountedRef.current = false;
            streamRef.current?.getTracks().forEach((track) => track.stop());
            streamRef.current = null;
        };
    }, []);

    async function handleJoinVoiceChat(): Promise<void> {
        if (micStatus !== "idle") return;

        setMicError("");

        if (!navigator.mediaDevices?.getUserMedia) {
            setMicError("Open the app on localhost or HTTPS to use the microphone.");
            return;
        }

        setMicStatus("requesting");

        try {
            const stream = await navigator.mediaDevices.getUserMedia({
                audio: {
                    echoCancellation: false,
                    noiseSuppression: false,
                    autoGainControl: false,
                },
            });

            // The permission prompt can stay open after the user leaves the page.
            if (!mountedRef.current) {
                stream.getTracks().forEach((track) => track.stop());
                return;
            }

            streamRef.current = stream;
            setMicStatus("active");
        } catch (error) {
            if (!mountedRef.current) return;

            const denied =
                error instanceof DOMException && error.name === "NotAllowedError";

            setMicError(
                denied
                    ? "Microphone access was denied. Allow it in your browser and try again."
                    : "Could not open the microphone. Check your input device and try again.",
            );
            setMicStatus("idle");
        }
    }

    function handleMuteMicrophone(): void {
        const stream = streamRef.current;
        if (!stream) return;

        const enableMicrophone = micStatus === "muted";

        for (const track of stream.getAudioTracks()) {
            track.enabled = enableMicrophone;
        }

        setMicStatus(enableMicrophone ? "active" : "muted");
    }

    function handleLeaveVoiceChat(): void {
        call.closeCall();
        streamRef.current?.getTracks().forEach((track) => track.stop());
        streamRef.current = null;

        setIncoming("");
        setMicError("");
        setMicStatus("idle");
    }

    return (
        <main>
            <h1>Voice chat</h1>

            <div role="group" aria-label="Microphone controls">
                <button
                    type="button"
                    onClick={handleJoinVoiceChat}
                    disabled={micStatus !== "idle"}
                >
                    {micStatus === "requesting" ? "Opening microphone…" : "Join voice chat"}
                </button>

                <button
                    type="button"
                    onClick={handleMuteMicrophone}
                    disabled={!micOpen}
                >
                    {micStatus === "muted" ? "Unmute microphone" : "Mute microphone"}
                </button>

                <button
                    type="button"
                    onClick={handleLeaveVoiceChat}
                    disabled={!micOpen}
                >
                    Leave voice chat
                </button>
            </div>

            {micError && <p role="alert">{micError}</p>}

            <section>
                <h2>Connect two players</h2>
                <p>
                    Both players join voice chat. One player creates an offer and sends it
                    to the other. The other player applies the offer and sends the answer
                    back. The first player then applies the answer.
                </p>

                <button type="button" onClick={call.createOffer} disabled={!micOpen}>
                    Create offer
                </button>

                <p>
                    <label>
                        Message to send
                        <br />
                        <textarea
                            value={call.outgoing}
                            readOnly
                            rows={4}
                            cols={50}
                            placeholder="Your offer or answer will appear here."
                        />
                    </label>
                </p>

                <p>
                    <label>
                        Message from the other player
                        <br />
                        <textarea
                            value={incoming}
                            onChange={(event) => setIncoming(event.target.value)}
                            rows={4}
                            cols={50}
                            spellCheck={false}
                            placeholder="Paste their offer or answer here."
                        />
                    </label>
                </p>

                <button
                    type="button"
                    onClick={() => call.applyMessage(incoming)}
                    disabled={!micOpen || !incoming.trim()}
                >
                    Apply message
                </button>

                <p role="status">{call.status}</p>
                {call.callError && <p role="alert">{call.callError}</p>}
            </section>

            <section>
                <h2>Other player’s audio</h2>
                <audio ref={call.remoteAudioRef} autoPlay controls />
            </section>
        </main>
    );
}