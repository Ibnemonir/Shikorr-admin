const functions = require("firebase-functions");
const admin = require("firebase-admin");
const crypto = require("crypto");
const nodemailer = require("nodemailer");

admin.initializeApp();
const db = admin.firestore();

function verifySignature(rawBody, signatureHeader, secret) {
  if (!signatureHeader || !secret) return false;
  const expected = "sha256=" + crypto.createHmac("sha256", secret).update(rawBody).digest("hex");
  const a = Buffer.from(signatureHeader);
  const b = Buffer.from(expected);
  return a.length === b.length && crypto.timingSafeEqual(a, b);
}

async function sendEmailAlert(order) {
  const host = process.env.SMTP_HOST;
  const user = process.env.SMTP_USER;
  const pass = process.env.SMTP_PASS;
  const to = process.env.ALERT_EMAIL_TO;
  if (!host || !user || !pass || !to) return;

  const transporter = nodemailer.createTransport({
    host,
    port: Number(process.env.SMTP_PORT || 587),
    secure: Number(process.env.SMTP_PORT) === 465,
    auth: { user, pass },
  });

  await transporter.sendMail({
    from: `"Shikorr Hub" <${user}>`,
    to,
    subject: `নতুন অর্ডার #${order.orderId} - ${order.customerName || "Customer"}`,
    text: `Source: ${order.source}\nPhone: ${order.phone}\nTotal: ${order.totalAmount} BDT\nAddress: ${order.address}`,
  });
}

exports.shikorrOrdersWebhook = functions.https.onRequest(async (req, res) => {
  if (req.method !== "POST") {
    return res.status(405).json({ ok: false, message: "Method not allowed" });
  }

  const secret = process.env.SHIKORR_HUB_WEBHOOK_SECRET;
  const ownerUid = process.env.SHIKORR_OWNER_UID;
  const rawBody = req.rawBody ? req.rawBody.toString("utf8") : JSON.stringify(req.body || {});
  const sig = req.get("X-Shikorr-Signature");

  if (!verifySignature(rawBody, sig, secret)) {
    return res.status(401).json({ ok: false, message: "Invalid HMAC signature" });
  }

  if (!ownerUid) {
    return res.status(500).json({ ok: false, message: "SHIKORR_OWNER_UID is not configured" });
  }

  const data = req.body || {};
  const source = String(data.source || "shikorr.com").slice(0, 60);
  const orderId = String(data.order_id || "").slice(0, 80);
  if (!orderId) {
    return res.status(400).json({ ok: false, message: "order_id is required" });
  }

  const docId = `${source}_${orderId}`.replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 120);
  const totalAmount = Number(data.total_amount || 0);
  const advancePaid = Number(data.advance_paid || 0);
  const orderDoc = {
    userId: ownerUid,
    source,
    externalOrderId: orderId,
    customerName: String(data.customer_name || "").slice(0, 120),
    phone: String(data.phone || "").slice(0, 40),
    email: String(data.email || "").slice(0, 120),
    productDetails: Array.isArray(data.items)
      ? data.items.map((i) => (typeof i === "string" ? i : i.name || "")).filter(Boolean).join(", ").slice(0, 500)
      : String(data.product_details || "Order from " + source).slice(0, 500),
    quantity: Math.max(1, Number(data.quantity || 1)),
    totalAmount: Number.isFinite(totalAmount) ? totalAmount : 0,
    advancePaid: Number.isFinite(advancePaid) ? advancePaid : 0,
    deliveryArea: data.delivery_area === "inside_brahmanbaria" ? "INSIDE_BRAHMANBARIA" : "OUTSIDE_BRAHMANBARIA",
    address: String(data.address || "").slice(0, 500),
    courier: String(data.courier || "STEADFAST").toUpperCase(),
    trackingId: String(data.tracking_id || "").slice(0, 100),
    assignedHandler: "মনির হোসেন",
    status: "PENDING",
    followUpDate: "",
    note: String(data.note || "Synced via webhook").slice(0, 500),
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  };

  const userRef = db.collection("users").doc(ownerUid);
  await userRef.collection("orders").doc(docId).set(orderDoc, { merge: true });
  await userRef.collection("notifications").add({
    userId: ownerUid,
    title: `নতুন অর্ডার #${orderId}`,
    body: `${orderDoc.customerName} (${orderDoc.phone}) - ৳${orderDoc.totalAmount}`,
    category: "ORDER",
    readState: false,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  try {
    await sendEmailAlert(orderDoc);
  } catch (err) {
    console.error("Email alert failed:", err.message);
  }

  return res.status(200).json({ ok: true, id: docId });
});
