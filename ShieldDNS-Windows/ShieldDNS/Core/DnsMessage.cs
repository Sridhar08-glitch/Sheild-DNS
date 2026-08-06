using System.Text;

namespace ShieldDNS.Core;

/// <summary>Minimal DNS wire-format parser/builder (RFC 1035).</summary>
public class DnsMessage
{
    public ushort Id        { get; private set; }
    public bool   IsQuery   { get; private set; }
    public byte   RCode     { get; private set; }
    public List<DnsQuestion> Questions { get; } = new();
    public List<DnsRecord>   Answers   { get; } = new();

    public string PrimaryName => Questions.Count > 0 ? Questions[0].Name : "";
    public ushort PrimaryType => Questions.Count > 0 ? Questions[0].Type : (ushort)0;
    public string? FirstIp    => Answers.FirstOrDefault(a => a.Type is 1 or 28)?.Data;
    public IEnumerable<string> CnameHops => Answers.Where(a => a.Type == 5).Select(a => a.Data ?? "");
    public uint MinTtl => Answers.Any() ? Answers.Min(a => a.Ttl) : 60;

    public static DnsMessage? TryParse(byte[] data)
    {
        try { return Parse(data); } catch { return null; }
    }

    public static DnsMessage Parse(byte[] data)
    {
        int off = 0;
        var msg = new DnsMessage
        {
            Id      = ReadU16(data, ref off),
        };
        ushort flags = ReadU16(data, ref off);
        msg.IsQuery = (flags & 0x8000) == 0;
        msg.RCode   = (byte)(flags & 0x0F);

        int qdCount = ReadU16(data, ref off);
        int anCount = ReadU16(data, ref off);
        off += 4; // ns + ar counts

        for (int i = 0; i < qdCount; i++)
        {
            msg.Questions.Add(new DnsQuestion
            {
                Name  = ReadName(data, ref off),
                Type  = ReadU16(data, ref off),
                Class = ReadU16(data, ref off),
            });
        }
        for (int i = 0; i < anCount; i++)
        {
            var r = TryReadRecord(data, ref off);
            if (r != null) msg.Answers.Add(r);
        }
        return msg;
    }

    private static DnsRecord? TryReadRecord(byte[] data, ref int off)
    {
        try
        {
            var r = new DnsRecord
            {
                Name  = ReadName(data, ref off),
                Type  = ReadU16(data, ref off),
                Class = ReadU16(data, ref off),
                Ttl   = ReadU32(data, ref off),
            };
            int rdLen = ReadU16(data, ref off);
            if (r.Type == 1 && rdLen == 4)
                r.Data = $"{data[off]}.{data[off+1]}.{data[off+2]}.{data[off+3]}";
            else if (r.Type == 5)
            {
                int p = off; r.Data = ReadName(data, ref p);
            }
            else if (r.Type == 28 && rdLen == 16)
            {
                var sb = new StringBuilder();
                for (int i = 0; i < 16; i += 2)
                    sb.Append((i > 0 ? ":" : "") + $"{data[off+i]:x2}{data[off+i+1]:x2}");
                r.Data = sb.ToString();
            }
            off += rdLen;
            return r;
        }
        catch { return null; }
    }

    public static byte[] NxDomain(byte[] query)
    {
        var r = (byte[])query.Clone();
        if (r.Length >= 4)  { r[2] = 0x81; r[3] = 0x83; }
        if (r.Length >= 12) { r[6]=r[7]=r[8]=r[9]=r[10]=r[11]=0; }
        return r;
    }

    public static byte[] ServFail(byte[] query)
    {
        var r = (byte[])query.Clone();
        if (r.Length >= 4)  { r[2] = 0x81; r[3] = 0x82; }
        if (r.Length >= 12) { r[6]=r[7]=r[8]=r[9]=r[10]=r[11]=0; }
        return r;
    }

    public static void RewriteId(byte[] response, ushort id)
    {
        if (response.Length >= 2) { response[0]=(byte)(id>>8); response[1]=(byte)(id&0xFF); }
    }

    private static string ReadName(byte[] d, ref int off)
    {
        var parts = new List<string>();
        int guard = 0;
        while (off < d.Length && guard++ < 128)
        {
            byte len = d[off];
            if (len == 0) { off++; break; }
            if ((len & 0xC0) == 0xC0)
            {
                int ptr = ((len & 0x3F) << 8) | d[off + 1];
                off += 2;
                int p = ptr;
                parts.Add(ReadName(d, ref p));
                break;
            }
            off++;
            parts.Add(Encoding.ASCII.GetString(d, off, len));
            off += len;
        }
        return string.Join(".", parts).ToLowerInvariant().TrimEnd('.');
    }

    private static ushort ReadU16(byte[] d, ref int off) { var v=(ushort)((d[off]<<8)|d[off+1]); off+=2; return v; }
    private static uint   ReadU32(byte[] d, ref int off) { var v=(uint)((d[off]<<24)|(d[off+1]<<16)|(d[off+2]<<8)|d[off+3]); off+=4; return v; }
}

public class DnsQuestion { public string Name=""; public ushort Type,Class; }
public class DnsRecord    { public string Name=""; public ushort Type,Class; public uint Ttl; public string? Data; }
