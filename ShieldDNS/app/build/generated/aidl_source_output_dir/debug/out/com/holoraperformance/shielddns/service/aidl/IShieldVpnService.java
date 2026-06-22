/*
 * This file is auto-generated.  DO NOT MODIFY.
 */
package com.holoraperformance.shielddns.service.aidl;
/** IPC surface between the UI process and the isolated :vpn process. */
public interface IShieldVpnService extends android.os.IInterface
{
  /** Default implementation for IShieldVpnService. */
  public static class Default implements com.holoraperformance.shielddns.service.aidl.IShieldVpnService
  {
    @Override public com.holoraperformance.shielddns.service.aidl.VpnState getVpnState() throws android.os.RemoteException
    {
      return null;
    }
    @Override public com.holoraperformance.shielddns.service.aidl.RealtimeStats getRealtimeStats() throws android.os.RemoteException
    {
      return null;
    }
    @Override public void updateWhitelist(java.lang.String domain) throws android.os.RemoteException
    {
    }
    @Override public void updateFirewallRule(int uid, com.holoraperformance.shielddns.service.aidl.FirewallRuleParcel rule) throws android.os.RemoteException
    {
    }
    @Override public void setProtectionLevel(int level) throws android.os.RemoteException
    {
    }
    @Override public void blockDomain(java.lang.String domain) throws android.os.RemoteException
    {
    }
    @Override public void blockChain(java.lang.String chainId) throws android.os.RemoteException
    {
    }
    // Live (in-memory, session-only) data for the Logs / Timeline / Chains UI.
    @Override public java.util.List<com.holoraperformance.shielddns.service.aidl.DnsEventParcel> getRecentEvents(int max) throws android.os.RemoteException
    {
      return null;
    }
    @Override public java.util.List<com.holoraperformance.shielddns.service.aidl.DnsEventParcel> getTimeline(int windowSeconds) throws android.os.RemoteException
    {
      return null;
    }
    @Override public java.util.List<com.holoraperformance.shielddns.service.aidl.RedirectChainParcel> getChains() throws android.os.RemoteException
    {
      return null;
    }
    @Override public void clearBuffer() throws android.os.RemoteException
    {
    }
    @Override public void blockDomains(java.util.List<java.lang.String> domains) throws android.os.RemoteException
    {
    }
    @Override
    public android.os.IBinder asBinder() {
      return null;
    }
  }
  /** Local-side IPC implementation stub class. */
  public static abstract class Stub extends android.os.Binder implements com.holoraperformance.shielddns.service.aidl.IShieldVpnService
  {
    /** Construct the stub at attach it to the interface. */
    public Stub()
    {
      this.attachInterface(this, DESCRIPTOR);
    }
    /**
     * Cast an IBinder object into an com.holoraperformance.shielddns.service.aidl.IShieldVpnService interface,
     * generating a proxy if needed.
     */
    public static com.holoraperformance.shielddns.service.aidl.IShieldVpnService asInterface(android.os.IBinder obj)
    {
      if ((obj==null)) {
        return null;
      }
      android.os.IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
      if (((iin!=null)&&(iin instanceof com.holoraperformance.shielddns.service.aidl.IShieldVpnService))) {
        return ((com.holoraperformance.shielddns.service.aidl.IShieldVpnService)iin);
      }
      return new com.holoraperformance.shielddns.service.aidl.IShieldVpnService.Stub.Proxy(obj);
    }
    @Override public android.os.IBinder asBinder()
    {
      return this;
    }
    @Override public boolean onTransact(int code, android.os.Parcel data, android.os.Parcel reply, int flags) throws android.os.RemoteException
    {
      java.lang.String descriptor = DESCRIPTOR;
      if (code >= android.os.IBinder.FIRST_CALL_TRANSACTION && code <= android.os.IBinder.LAST_CALL_TRANSACTION) {
        data.enforceInterface(descriptor);
      }
      switch (code)
      {
        case INTERFACE_TRANSACTION:
        {
          reply.writeString(descriptor);
          return true;
        }
      }
      switch (code)
      {
        case TRANSACTION_getVpnState:
        {
          com.holoraperformance.shielddns.service.aidl.VpnState _result = this.getVpnState();
          reply.writeNoException();
          _Parcel.writeTypedObject(reply, _result, android.os.Parcelable.PARCELABLE_WRITE_RETURN_VALUE);
          break;
        }
        case TRANSACTION_getRealtimeStats:
        {
          com.holoraperformance.shielddns.service.aidl.RealtimeStats _result = this.getRealtimeStats();
          reply.writeNoException();
          _Parcel.writeTypedObject(reply, _result, android.os.Parcelable.PARCELABLE_WRITE_RETURN_VALUE);
          break;
        }
        case TRANSACTION_updateWhitelist:
        {
          java.lang.String _arg0;
          _arg0 = data.readString();
          this.updateWhitelist(_arg0);
          reply.writeNoException();
          break;
        }
        case TRANSACTION_updateFirewallRule:
        {
          int _arg0;
          _arg0 = data.readInt();
          com.holoraperformance.shielddns.service.aidl.FirewallRuleParcel _arg1;
          _arg1 = _Parcel.readTypedObject(data, com.holoraperformance.shielddns.service.aidl.FirewallRuleParcel.CREATOR);
          this.updateFirewallRule(_arg0, _arg1);
          reply.writeNoException();
          break;
        }
        case TRANSACTION_setProtectionLevel:
        {
          int _arg0;
          _arg0 = data.readInt();
          this.setProtectionLevel(_arg0);
          reply.writeNoException();
          break;
        }
        case TRANSACTION_blockDomain:
        {
          java.lang.String _arg0;
          _arg0 = data.readString();
          this.blockDomain(_arg0);
          reply.writeNoException();
          break;
        }
        case TRANSACTION_blockChain:
        {
          java.lang.String _arg0;
          _arg0 = data.readString();
          this.blockChain(_arg0);
          reply.writeNoException();
          break;
        }
        case TRANSACTION_getRecentEvents:
        {
          int _arg0;
          _arg0 = data.readInt();
          java.util.List<com.holoraperformance.shielddns.service.aidl.DnsEventParcel> _result = this.getRecentEvents(_arg0);
          reply.writeNoException();
          _Parcel.writeTypedList(reply, _result, android.os.Parcelable.PARCELABLE_WRITE_RETURN_VALUE);
          break;
        }
        case TRANSACTION_getTimeline:
        {
          int _arg0;
          _arg0 = data.readInt();
          java.util.List<com.holoraperformance.shielddns.service.aidl.DnsEventParcel> _result = this.getTimeline(_arg0);
          reply.writeNoException();
          _Parcel.writeTypedList(reply, _result, android.os.Parcelable.PARCELABLE_WRITE_RETURN_VALUE);
          break;
        }
        case TRANSACTION_getChains:
        {
          java.util.List<com.holoraperformance.shielddns.service.aidl.RedirectChainParcel> _result = this.getChains();
          reply.writeNoException();
          _Parcel.writeTypedList(reply, _result, android.os.Parcelable.PARCELABLE_WRITE_RETURN_VALUE);
          break;
        }
        case TRANSACTION_clearBuffer:
        {
          this.clearBuffer();
          reply.writeNoException();
          break;
        }
        case TRANSACTION_blockDomains:
        {
          java.util.List<java.lang.String> _arg0;
          _arg0 = data.createStringArrayList();
          this.blockDomains(_arg0);
          reply.writeNoException();
          break;
        }
        default:
        {
          return super.onTransact(code, data, reply, flags);
        }
      }
      return true;
    }
    private static class Proxy implements com.holoraperformance.shielddns.service.aidl.IShieldVpnService
    {
      private android.os.IBinder mRemote;
      Proxy(android.os.IBinder remote)
      {
        mRemote = remote;
      }
      @Override public android.os.IBinder asBinder()
      {
        return mRemote;
      }
      public java.lang.String getInterfaceDescriptor()
      {
        return DESCRIPTOR;
      }
      @Override public com.holoraperformance.shielddns.service.aidl.VpnState getVpnState() throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        com.holoraperformance.shielddns.service.aidl.VpnState _result;
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          boolean _status = mRemote.transact(Stub.TRANSACTION_getVpnState, _data, _reply, 0);
          _reply.readException();
          _result = _Parcel.readTypedObject(_reply, com.holoraperformance.shielddns.service.aidl.VpnState.CREATOR);
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
        return _result;
      }
      @Override public com.holoraperformance.shielddns.service.aidl.RealtimeStats getRealtimeStats() throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        com.holoraperformance.shielddns.service.aidl.RealtimeStats _result;
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          boolean _status = mRemote.transact(Stub.TRANSACTION_getRealtimeStats, _data, _reply, 0);
          _reply.readException();
          _result = _Parcel.readTypedObject(_reply, com.holoraperformance.shielddns.service.aidl.RealtimeStats.CREATOR);
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
        return _result;
      }
      @Override public void updateWhitelist(java.lang.String domain) throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          _data.writeString(domain);
          boolean _status = mRemote.transact(Stub.TRANSACTION_updateWhitelist, _data, _reply, 0);
          _reply.readException();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
      }
      @Override public void updateFirewallRule(int uid, com.holoraperformance.shielddns.service.aidl.FirewallRuleParcel rule) throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          _data.writeInt(uid);
          _Parcel.writeTypedObject(_data, rule, 0);
          boolean _status = mRemote.transact(Stub.TRANSACTION_updateFirewallRule, _data, _reply, 0);
          _reply.readException();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
      }
      @Override public void setProtectionLevel(int level) throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          _data.writeInt(level);
          boolean _status = mRemote.transact(Stub.TRANSACTION_setProtectionLevel, _data, _reply, 0);
          _reply.readException();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
      }
      @Override public void blockDomain(java.lang.String domain) throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          _data.writeString(domain);
          boolean _status = mRemote.transact(Stub.TRANSACTION_blockDomain, _data, _reply, 0);
          _reply.readException();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
      }
      @Override public void blockChain(java.lang.String chainId) throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          _data.writeString(chainId);
          boolean _status = mRemote.transact(Stub.TRANSACTION_blockChain, _data, _reply, 0);
          _reply.readException();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
      }
      // Live (in-memory, session-only) data for the Logs / Timeline / Chains UI.
      @Override public java.util.List<com.holoraperformance.shielddns.service.aidl.DnsEventParcel> getRecentEvents(int max) throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        java.util.List<com.holoraperformance.shielddns.service.aidl.DnsEventParcel> _result;
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          _data.writeInt(max);
          boolean _status = mRemote.transact(Stub.TRANSACTION_getRecentEvents, _data, _reply, 0);
          _reply.readException();
          _result = _reply.createTypedArrayList(com.holoraperformance.shielddns.service.aidl.DnsEventParcel.CREATOR);
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
        return _result;
      }
      @Override public java.util.List<com.holoraperformance.shielddns.service.aidl.DnsEventParcel> getTimeline(int windowSeconds) throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        java.util.List<com.holoraperformance.shielddns.service.aidl.DnsEventParcel> _result;
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          _data.writeInt(windowSeconds);
          boolean _status = mRemote.transact(Stub.TRANSACTION_getTimeline, _data, _reply, 0);
          _reply.readException();
          _result = _reply.createTypedArrayList(com.holoraperformance.shielddns.service.aidl.DnsEventParcel.CREATOR);
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
        return _result;
      }
      @Override public java.util.List<com.holoraperformance.shielddns.service.aidl.RedirectChainParcel> getChains() throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        java.util.List<com.holoraperformance.shielddns.service.aidl.RedirectChainParcel> _result;
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          boolean _status = mRemote.transact(Stub.TRANSACTION_getChains, _data, _reply, 0);
          _reply.readException();
          _result = _reply.createTypedArrayList(com.holoraperformance.shielddns.service.aidl.RedirectChainParcel.CREATOR);
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
        return _result;
      }
      @Override public void clearBuffer() throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          boolean _status = mRemote.transact(Stub.TRANSACTION_clearBuffer, _data, _reply, 0);
          _reply.readException();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
      }
      @Override public void blockDomains(java.util.List<java.lang.String> domains) throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          _data.writeStringList(domains);
          boolean _status = mRemote.transact(Stub.TRANSACTION_blockDomains, _data, _reply, 0);
          _reply.readException();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
      }
    }
    static final int TRANSACTION_getVpnState = (android.os.IBinder.FIRST_CALL_TRANSACTION + 0);
    static final int TRANSACTION_getRealtimeStats = (android.os.IBinder.FIRST_CALL_TRANSACTION + 1);
    static final int TRANSACTION_updateWhitelist = (android.os.IBinder.FIRST_CALL_TRANSACTION + 2);
    static final int TRANSACTION_updateFirewallRule = (android.os.IBinder.FIRST_CALL_TRANSACTION + 3);
    static final int TRANSACTION_setProtectionLevel = (android.os.IBinder.FIRST_CALL_TRANSACTION + 4);
    static final int TRANSACTION_blockDomain = (android.os.IBinder.FIRST_CALL_TRANSACTION + 5);
    static final int TRANSACTION_blockChain = (android.os.IBinder.FIRST_CALL_TRANSACTION + 6);
    static final int TRANSACTION_getRecentEvents = (android.os.IBinder.FIRST_CALL_TRANSACTION + 7);
    static final int TRANSACTION_getTimeline = (android.os.IBinder.FIRST_CALL_TRANSACTION + 8);
    static final int TRANSACTION_getChains = (android.os.IBinder.FIRST_CALL_TRANSACTION + 9);
    static final int TRANSACTION_clearBuffer = (android.os.IBinder.FIRST_CALL_TRANSACTION + 10);
    static final int TRANSACTION_blockDomains = (android.os.IBinder.FIRST_CALL_TRANSACTION + 11);
  }
  public static final java.lang.String DESCRIPTOR = "com.holoraperformance.shielddns.service.aidl.IShieldVpnService";
  public com.holoraperformance.shielddns.service.aidl.VpnState getVpnState() throws android.os.RemoteException;
  public com.holoraperformance.shielddns.service.aidl.RealtimeStats getRealtimeStats() throws android.os.RemoteException;
  public void updateWhitelist(java.lang.String domain) throws android.os.RemoteException;
  public void updateFirewallRule(int uid, com.holoraperformance.shielddns.service.aidl.FirewallRuleParcel rule) throws android.os.RemoteException;
  public void setProtectionLevel(int level) throws android.os.RemoteException;
  public void blockDomain(java.lang.String domain) throws android.os.RemoteException;
  public void blockChain(java.lang.String chainId) throws android.os.RemoteException;
  // Live (in-memory, session-only) data for the Logs / Timeline / Chains UI.
  public java.util.List<com.holoraperformance.shielddns.service.aidl.DnsEventParcel> getRecentEvents(int max) throws android.os.RemoteException;
  public java.util.List<com.holoraperformance.shielddns.service.aidl.DnsEventParcel> getTimeline(int windowSeconds) throws android.os.RemoteException;
  public java.util.List<com.holoraperformance.shielddns.service.aidl.RedirectChainParcel> getChains() throws android.os.RemoteException;
  public void clearBuffer() throws android.os.RemoteException;
  public void blockDomains(java.util.List<java.lang.String> domains) throws android.os.RemoteException;
  /** @hide */
  static class _Parcel {
    static private <T> T readTypedObject(
        android.os.Parcel parcel,
        android.os.Parcelable.Creator<T> c) {
      if (parcel.readInt() != 0) {
          return c.createFromParcel(parcel);
      } else {
          return null;
      }
    }
    static private <T extends android.os.Parcelable> void writeTypedObject(
        android.os.Parcel parcel, T value, int parcelableFlags) {
      if (value != null) {
        parcel.writeInt(1);
        value.writeToParcel(parcel, parcelableFlags);
      } else {
        parcel.writeInt(0);
      }
    }
    static private <T extends android.os.Parcelable> void writeTypedList(
        android.os.Parcel parcel, java.util.List<T> value, int parcelableFlags) {
      if (value == null) {
        parcel.writeInt(-1);
      } else {
        int N = value.size();
        int i = 0;
        parcel.writeInt(N);
        while (i < N) {
    writeTypedObject(parcel, value.get(i), parcelableFlags);
          i++;
        }
      }
    }
  }
}
