using System.Net;
using System.Net.Sockets;

namespace ShieldDNS.Core;

/// <summary>UDP DNS server bound to 127.0.0.1:53. Each datagram is handled asynchronously.</summary>
public class DnsServer : IDisposable
{
    private UdpClient?             _udp;
    private CancellationTokenSource? _cts;
    private readonly DnsResolutionEngine _engine;

    public bool  IsRunning { get; private set; }
    public int   Port      { get; }

    public event Action<Exception>? OnError;

    public DnsServer(DnsResolutionEngine engine, int port = 53)
    {
        _engine = engine;
        Port    = port;
    }

    public void Start()
    {
        if (IsRunning) return;
        _cts = new CancellationTokenSource();
        _udp = new UdpClient(new IPEndPoint(IPAddress.Loopback, Port));
        IsRunning = true;
        _ = RunLoopAsync(_cts.Token);
    }

    public void Stop()
    {
        IsRunning = false;
        _cts?.Cancel();
        _udp?.Close();
        _udp?.Dispose();
        _udp = null;
    }

    private async Task RunLoopAsync(CancellationToken ct)
    {
        var udp = _udp!;
        while (!ct.IsCancellationRequested)
        {
            try
            {
                var result = await udp.ReceiveAsync(ct).ConfigureAwait(false);
                var client = result.RemoteEndPoint;
                var data   = result.Buffer;
                _ = HandleAsync(udp, data, client, ct);
            }
            catch (OperationCanceledException) { break; }
            catch (ObjectDisposedException)    { break; }
            catch (Exception ex) { OnError?.Invoke(ex); }
        }
    }

    private async Task HandleAsync(UdpClient udp, byte[] query, IPEndPoint client, CancellationToken ct)
    {
        try
        {
            var response = await _engine.HandleAsync(query, ct).ConfigureAwait(false);
            await udp.SendAsync(response, response.Length, client).ConfigureAwait(false);
        }
        catch { /* client gone */ }
    }

    public void Dispose() => Stop();
}
