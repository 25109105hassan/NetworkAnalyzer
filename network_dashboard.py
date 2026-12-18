import streamlit as st
import pandas as pd
import plotly.express as px
from scapy.all import sniff, get_working_ifaces, IP, TCP, UDP, ICMP, DNS, DNSQR
from datetime import datetime

# --- Page Configuration ---
st.set_page_config(page_title="Deep Network Analyzer", page_icon="🛡️", layout="wide")
st.title("🛡️ Deep Network Traffic & Security Analyzer (Windows 11)")
st.markdown("Real-time packet inspection, protocol analytics, and anomaly detection.")

# --- Detect Windows Network Interfaces ---
def get_windows_interfaces():
    ifaces = get_working_ifaces()
    iface_map = {}
    for iface in ifaces:
        # Friendly name (e.g., Wi-Fi, Ethernet) mapped to actual Scapy interface
        label = f"{iface.description} ({iface.ip})" if iface.ip else iface.description
        iface_map[label] = iface.name
    return iface_map

iface_dict = get_windows_interfaces()

# --- Sidebar Controls ---
st.sidebar.header("⚙️ Capture Settings")
selected_label = st.sidebar.selectbox(
    "Select Windows Network Adapter",
    options=["Default (Auto)"] + list(iface_dict.keys())
)
packet_count = st.sidebar.slider("Packets per Capture Batch", min_value=20, max_value=300, value=100, step=20)
port_scan_threshold = st.sidebar.number_input("Port Scan Alert Threshold (Unique Ports)", min_value=5, max_value=50, value=10)

if "packets_df" not in st.session_state:
    st.session_state.packets_df = pd.DataFrame()

# --- Packet Parsing Function ---
def capture_packets(count, iface_name):
    captured_data = []

    def process_packet(pkt):
        if IP in pkt:
            src_ip = pkt[IP].src
            dst_ip = pkt[IP].dst
            pkt_len = len(pkt)
            timestamp = datetime.now().strftime("%H:%M:%S.%f")[:-3]

            protocol = "Other"
            src_port = None
            dst_port = None
            info = ""

            if TCP in pkt:
                protocol = "TCP"
                src_port = pkt[TCP].sport
                dst_port = pkt[TCP].dport
                flags = str(pkt[TCP].flags)
                info = f"Port {src_port} → {dst_port} [Flags: {flags}]"
                if dst_port == 80 or src_port == 80:
                    protocol = "HTTP"
                elif dst_port == 443 or src_port == 443:
                    protocol = "HTTPS"
            elif UDP in pkt:
                protocol = "UDP"
                src_port = pkt[UDP].sport
                dst_port = pkt[UDP].dport
                info = f"Port {src_port} → {dst_port}"
                if DNS in pkt and pkt.haslayer(DNSQR):
                    protocol = "DNS"
                    query = pkt[DNSQR].qname.decode("utf-8", errors="ignore")
                    info = f"DNS Query: {query}"
            elif ICMP in pkt:
                protocol = "ICMP"
                info = f"Type: {pkt[ICMP].type} Code: {pkt[ICMP].code}"

            captured_data.append({
                "Time": timestamp,
                "Source IP": src_ip,
                "Destination IP": dst_ip,
                "Protocol": protocol,
                "Src Port": src_port,
                "Dst Port": dst_port,
                "Length (Bytes)": pkt_len,
                "Details": info
            })

    kwargs = {"prn": process_packet, "count": count, "store": False}
    if iface_name:
        kwargs["iface"] = iface_name

    sniff(**kwargs)
    return pd.DataFrame(captured_data)

# --- Trigger Capture ---
col_btn1, col_btn2 = st.columns([1, 5])
with col_btn1:
    start_btn = st.button("🚀 Capture Live Traffic", type="primary")
with col_btn2:
    if st.button("🗑️ Clear Data"):
        st.session_state.packets_df = pd.DataFrame()
        st.rerun()

if start_btn:
    chosen_iface = None if selected_label == "Default (Auto)" else iface_dict[selected_label]
    with st.spinner(f"Capturing {packet_count} packets on Windows... Open a webpage or run ping!"):
        try:
            new_df = capture_packets(packet_count, chosen_iface)
            st.session_state.packets_df = pd.concat([st.session_state.packets_df, new_df], ignore_index=True)
        except Exception as e:
            st.error(f"Capture Error: {e}. Ensure Npcap is installed and VS Code is running as Administrator.")

df = st.session_state.packets_df

# --- Dashboard Visuals ---
if not df.empty:
    st.subheader("📊 Live Network Summary")
    m1, m2, m3, m4 = st.columns(4)
    m1.metric("Total Packets", len(df))
    m2.metric("Total Bandwidth", f"{df['Length (Bytes)'].sum() / 1024:.2f} KB")
    m3.metric("Unique Source IPs", df["Source IP"].nunique())
    m4.metric("Top Protocol", df["Protocol"].mode()[0])

    # Security Alerts
    st.subheader("🚨 Security & Anomaly Alerts")
    alerts_found = False

    tcp_udp = df.dropna(subset=["Dst Port"])
    port_counts = tcp_udp.groupby("Source IP")["Dst Port"].nunique()
    scanners = port_counts[port_counts >= port_scan_threshold]

    for ip, count in scanners.items():
        st.warning(f"**Potential Port Scan Detected:** `{ip}` connected to **{count}** unique destination ports.")
        alerts_found = True

    http_pkts = df[df["Protocol"] == "HTTP"]
    if not http_pkts.empty:
        st.info(f"**Unencrypted Traffic Notice:** Detected **{len(http_pkts)}** plain HTTP packets (cleartext risk).")
        alerts_found = True

    if not alerts_found:
        st.success("No suspicious port scans or cleartext anomalies detected in this capture.")

    # Interactive Charts
    c1, c2 = st.columns(2)
    with c1:
        proto_counts = df["Protocol"].value_counts().reset_index()
        proto_counts.columns = ["Protocol", "Count"]
        fig_proto = px.pie(proto_counts, names="Protocol", values="Count", title="Protocol Distribution", hole=0.4)
        st.plotly_chart(fig_proto, use_container_width=True)

    with c2:
        top_ips = df["Source IP"].value_counts().head(10).reset_index()
        top_ips.columns = ["Source IP", "Packet Count"]
        fig_ip = px.bar(top_ips, x="Source IP", y="Packet Count", title="Top 10 Active Source IPs", color="Packet Count")
        st.plotly_chart(fig_ip, use_container_width=True)

    # Deep Packet Inspection Table
    st.subheader("🔍 Deep Packet Inspection Log")
    selected_proto = st.multiselect("Filter by Protocol", options=df["Protocol"].unique(), default=df["Protocol"].unique())
    filtered_df = df[df["Protocol"].isin(selected_proto)]
    st.dataframe(filtered_df, use_container_width=True, height=300)

    # CSV Download
    csv = filtered_df.to_csv(index=False).encode("utf-8")
    st.download_button("📥 Download Capture Report (CSV)", data=csv, file_name="windows_network_report.csv", mime="text/csv")
else:
    st.info("Select your Wi-Fi or Ethernet adapter in the left sidebar and click **🚀 Capture Live Traffic**.")
