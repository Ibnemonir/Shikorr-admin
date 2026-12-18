<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Log;

class ShikorrHubWebhookController extends Controller
{
    public function sendOrder(Request $request, $orderId): JsonResponse
    {
        $webhookUrl = config('services.shikorr_hub.url') ?? env('SHIKORR_HUB_WEBHOOK_URL');
        $secret     = config('services.shikorr_hub.secret') ?? env('SHIKORR_HUB_WEBHOOK_SECRET');

        if (empty($webhookUrl) || empty($secret)) {
            return response()->json(['ok' => false, 'message' => 'Webhook config missing.'], 500);
        }

        $parsedUrl = parse_url($webhookUrl);
        if (!$parsedUrl || ($parsedUrl['scheme'] ?? '') !== 'https') {
            return response()->json(['ok' => false, 'message' => 'HTTPS webhook URL required.'], 500);
        }

        $payload = [
            'event'          => 'order.created',
            'source'         => 'shikorr.com',
            'order_id'       => (string) $orderId,
            'customer_name'  => (string) $request->input('customer_name', ''),
            'phone'          => (string) $request->input('phone', ''),
            'email'          => (string) $request->input('email', ''),
            'address'        => (string) $request->input('address', ''),
            'delivery_area'  => (string) $request->input('delivery_area', 'outside_brahmanbaria'),
            'items'          => (array) $request->input('items', []),
            'total_amount'   => (float) $request->input('total_amount', 0),
            'advance_paid'   => (float) $request->input('advance_paid', 0),
            'payment_method' => (string) $request->input('payment_method', 'COD'),
            'status'         => (string) $request->input('status', 'Pending'),
            'timestamp'      => now()->toIso8601String(),
        ];

        $rawBody   = json_encode($payload, JSON_UNESCAPED_UNICODE);
        $signature = hash_hmac('sha256', $rawBody, $secret);

        try {
            $response = Http::timeout(15)
                ->withHeaders([
                    'Content-Type'        => 'application/json',
                    'X-Shikorr-Signature' => 'sha256=' . $signature,
                ])
                ->withBody($rawBody, 'application/json')
                ->post($webhookUrl);

            if ($response->failed()) {
                Log::warning('Shikorr Hub webhook failed', [
                    'order_id' => $orderId,
                    'status'   => $response->status(),
                ]);
                return response()->json(['ok' => false, 'message' => 'Webhook delivery failed.'], 502);
            }

            return response()->json(['ok' => true, 'message' => 'Order synced to Shikorr Hub.']);
        } catch (\Throwable $e) {
            Log::error('Shikorr Hub webhook exception', [
                'order_id' => $orderId,
                'error'    => $e->getMessage(),
            ]);
            return response()->json(['ok' => false, 'message' => 'Webhook request error.'], 500);
        }
    }
}
