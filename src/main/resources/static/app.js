
const canvas = document.getElementById("canvas");
const ctx = canvas.getContext("2d");

const status = document.getElementById("status");

const protocol =
    window.location.protocol === "https:" ? "wss:" : "ws:";

const socket = new WebSocket(
    `${protocol}//${window.location.host}/ws`
);

// Odbieramy dane jako ArrayBuffer, a nie tekst.
socket.binaryType = "arraybuffer";

socket.onopen = () => {
    status.textContent = "Connected";
    status.style.color = "green";
};

socket.onclose = () => {
    status.textContent = "Disconnected";
    status.style.color = "red";
};

socket.onerror = (error) => {
    console.error("WebSocket error:", error);
};

// Odbiór pojedynczego zdarzenia.
socket.onmessage = (event) => {

    const data = event.data;

    if (!(data instanceof ArrayBuffer) || data.byteLength !== 4) {
        console.error("Invalid binary message");
        return;
    }

    const view = new DataView(data);

    // Java ByteBuffer.putInt() zapisuje Big Endian.
    const value = view.getInt32(0, false);

    // Dekodowanie pozycji.
    const x = value & 0xFFF;
    const y = (value >>> 12) & 0xFFF;

    // Dekodowanie koloru.
    const colorByte = (value >>> 24) & 0xFF;

    const r = (colorByte >>> 5) & 0b111;
    const g = (colorByte >>> 2) & 0b111;
    const b = colorByte & 0b11;

    // Przywrócenie wartości RGB.
    const red = Math.floor(r * 255 / 7);
    const green = Math.floor(g * 255 / 7);
    const blue = Math.floor(b * 255 / 3);

    drawCircle(x, y, red, green, blue);
};

function drawCircle(x, y, red, green, blue) {

    ctx.beginPath();

    ctx.arc(x, y, 5, 0, Math.PI * 2);

    ctx.fillStyle = `rgb(${red}, ${green}, ${blue})`;

    ctx.fill();
}
