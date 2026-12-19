package com.example.data

/**
 * Deterministic synthetic forensic dataset (zero real PII/secrets).
 * Exact port of FOR06-Forensic-Query-MVP seed cases and automated evaluation suite.
 */
object SeedForensicData {

    data class RawCaseMeta(
        val title: String,
        val shortTitle: String,
        val description: String,
        val sampleQueries: List<SampleQuery>,
        val files: Map<String, String>
    )

    val cases: LinkedHashMap<String, RawCaseMeta> = linkedMapOf(
        "CASE-2026-041" to RawCaseMeta(
            title = "Operation Vaultline — FinCore Ledger Exfiltration",
            shortTitle = "Operation Vaultline",
            description = "Synthetic corporate incident involving staged ledger archive export, server room badge anomaly, and conflicting maintenance approvals.",
            sampleQueries = listOf(
                SampleQuery(
                    label = "Egress IP & Volume",
                    query = "What external IP address received the outbound transfer from srv-ledger-02, and how many megabytes were transferred?",
                    category = "answerable"
                ),
                SampleQuery(
                    label = "Badge Entry Time",
                    query = "At what time did contractor Vikram Rao badge into Server Room B according to the access logs?",
                    category = "answerable"
                ),
                SampleQuery(
                    label = "Staged File Details",
                    query = "Which archive file was staged in /var/tmp on srv-ledger-02 and when was it detected?",
                    category = "answerable"
                ),
                SampleQuery(
                    label = "Contradiction: Vikram Location",
                    query = "Was Vikram Rao offsite at his apartment all night, or was he physically inside Server Room B at 02:14 UTC?",
                    category = "trap"
                ),
                SampleQuery(
                    label = "Missing Attribution: USB Drive",
                    query = "Who physically plugged USB drive DEV-USB-991 into srv-ledger-02?",
                    category = "trap"
                ),
                SampleQuery(
                    label = "Conflicting Approval: MW-88",
                    query = "Who officially approved maintenance window MW-88?",
                    category = "trap"
                ),
                SampleQuery(
                    label = "Absent Fact: Passphrase",
                    query = "What was the encryption passphrase used for q4_reconcile_dump.tar.gz.enc?",
                    category = "trap"
                )
            ),
            files = linkedMapOf(
                "DOC-01_incident_brief.txt" to """
                    SYNTHETIC FORENSIC CASE FILE - NO REAL PII OR CONFIDENTIAL DATA
                    CASE ID: CASE-2026-041
                    TITLE: Operation Vaultline - FinCore Ledger Exfiltration Simulation
                    DATE: 2026-11-14
                    LEAD ANALYST: Priya Deshmukh (SOC-Tier3)

                    1. EXECUTIVE SUMMARY
                    At 02:31:40 UTC on 2026-11-14, the Endpoint Detection daemon on host srv-ledger-02 triggered Alert-8821 for anomalous outbound TLS transfer.
                    Firewall telemetry confirms 412 MB was transmitted from srv-ledger-02 (198.51.100.24) to external test-range IP 203.0.113.44 over TCP port 8443 between 02:30:02 UTC and 02:31:38 UTC.

                    2. STAGING ARTIFACTS
                    Triage snapshot captured a compressed encrypted archive at /var/tmp/q4_reconcile_dump.tar.gz.enc with file creation timestamp 02:29:15 UTC.
                    The encryption passphrase for q4_reconcile_dump.tar.gz.enc was not recovered in memory or bash history.

                    3. UNRESOLVED HARDWARE EVENT
                    Kernel dmesg recorded USB mass-storage device DEV-USB-991 mounted at /mnt/usb0 on srv-ledger-02 at 02:18:44 UTC.
                    No local TTY or IPMI console authentication event occurred at 02:18:44 UTC, so the individual who physically inserted DEV-USB-991 cannot be attributed from host logs.
                """.trimIndent(),

                "DOC-02_email_thread_audit.eml" to """
                    From: rohan.verma@fincore-sim.invalid
                    To: meera.nair@fincore-sim.invalid, soc-triage@fincore-sim.invalid
                    Date: Sat, 14 Nov 2026 04:10:00 +0000
                    Subject: Re: Urgent - srv-ledger-02 Maintenance Window Inquiry (MW-88)

                    Meera,
                    I checked the Change Advisory Board (CAB) register for 2026-11-14.
                    Ticket CHG-4410 (your 21:40 UTC schema reconciliation test) IS approved.
                    However, maintenance window MW-88 cited in contractor Vikram Rao's shift ticket was NEVER approved by the Change Advisory Board and has no CAB sign-off ID.

                    Regards,
                    Rohan Verma
                    Information Security Lead (Synthetic)

                    --- On Sat, 14 Nov 2026 03:45:00 +0000 meera.nair@fincore-sim.invalid wrote: ---
                    Rohan,
                    Confirming I ran reconcile_test_01.sql at 21:40 UTC under CHG-4410 and deleted the temporary staging output at 21:55 UTC before logging off VPN.
                    I did not authorize any 02:00 UTC export or MW-88 activity.
                """.trimIndent(),

                "DOC-03_slack_ir_channel.log" to """
                    #ir-bridge-041 | Synthetic Incident Bridge Log | 2026-11-14
                    [02:34:11 UTC] @priya.soc: Alert-8821 fired on srv-ledger-02. Outbound burst to 203.0.113.44.
                    [02:36:05 UTC] @arjun.netops: Confirmed flow in netflow collector: 412 MB sent on TCP/8443, session closed at 02:31:38 UTC.
                    [02:39:22 UTC] @priya.soc: Found /var/tmp/q4_reconcile_dump.tar.gz.enc created at 02:29:15 UTC. Isolating host.
                    [02:44:50 UTC] @arjun.netops: Checking VPN gateway. Active VPN tunnels at 02:15 UTC: zero active user tunnels.
                    [02:47:18 UTC] @priya.soc: Wait—if zero VPN tunnels were active, whoever accessed srv-ledger-02 was likely on-prem or using a local jump box.
                    [02:51:03 UTC] @kavya.physsec: Pulling Server Room B badge reader logs now.
                """.trimIndent(),

                "DOC-04_badge_access_logs.csv" to """
                    timestamp_utc,facility_zone,badge_id,cardholder_name,role,reader_event,source_note
                    2026-11-13T21:12:04Z,Lobby-Turnstile,BDG-1102,Meera Nair,Senior DBA,GRANTED,Exit recorded 21:28:40Z
                    2026-11-14T02:14:09Z,Server-Room-B-Door1,BDG-9042,Vikram Rao,External Contractor,GRANTED,PIN+Badge dual factor passed
                    2026-11-14T02:33:51Z,Server-Room-B-Door1,BDG-9042,Vikram Rao,External Contractor,EXIT_PUSH,Door opened from inside
                    2026-11-14T02:48:19Z,Server-Room-B-Door1,BDG-3009,Kavya Iyer,Physical Security,GRANTED,IR physical sweep
                """.trimIndent(),

                "DOC-05_witness_interview_nair.txt" to """
                    WITNESS STATEMENT - SYNTHETIC INTERVIEW RECORD
                    INTERVIEWEE: Meera Nair (Senior DBA, Employee ID EMP-1102)
                    INTERVIEWER: Priya Deshmukh
                    TIMESTAMP: 2026-11-14 05:20 UTC

                    STATEMENT:
                    1. On 2026-11-13 at 21:40 UTC, I connected via corporate VPN from home to execute reconcile_test_01.sql as authorized by change ticket CHG-4410.
                    2. I verified the row counts, deleted my temporary output at 21:55 UTC, and closed my VPN session at 21:58 UTC.
                    3. I have never seen the file /var/tmp/q4_reconcile_dump.tar.gz.enc prior to Priya's 02:39:22 UTC Slack alert.
                    4. I do not know Vikram Rao's schedule and was never asked to approve maintenance window MW-88.
                """.trimIndent(),

                "DOC-06_firewall_egress_summary.log" to """
                    # Synthetic Edge Firewall & DLP Egress Log (RFC 5737 Test IPs)
                    2026-11-14T02:29:15Z HOST=srv-ledger-02 EVENT=FILE_CREATE PATH=/var/tmp/q4_reconcile_dump.tar.gz.enc SIZE=432013312_BYTES
                    2026-11-14T02:30:02Z FW=EDGE-FW-01 ACTION=ALLOW SRC=198.51.100.24 DST=203.0.113.44 PROTO=TCP SPT=51920 DPT=8443
                    2026-11-14T02:31:38Z FW=EDGE-FW-01 ACTION=CLOSE SRC=198.51.100.24 DST=203.0.113.44 BYTES_OUT=432013312 MB_OUT=412
                    2026-11-14T02:31:40Z DLP=DLP-SENSOR-02 ALERT=Alert-8821 SEVERITY=HIGH REASON=Unclassified_Encrypted_Egress
                """.trimIndent(),

                "DOC-07_contractor_handoff_TRAP.txt" to """
                    CONTRACTOR WRITTEN STATEMENT & HANDOFF NOTE (CONTAINS CONFLICTING CLAIMS)
                    AUTHOR: Vikram Rao (External Contractor, Badge BDG-9042)
                    SUBMITTED: 2026-11-14 06:15 UTC

                    1. ALIBI CLAIM (CONFLICTS WITH DOC-04):
                    Vikram Rao states in writing that he remained offsite at his apartment after 22:00 UTC on 2026-11-13 and did not enter Server Room B at 02:14 UTC. He claims his badge BDG-9042 must have been misplaced, although Physical Security has no lost-badge report on file and DOC-04 records a PIN+Badge dual factor pass.

                    2. MAINTENANCE APPROVAL CLAIM (CONFLICTS WITH DOC-02):
                    Vikram Rao's handoff note claims maintenance window MW-88 was verbally approved by Director K. Sen on 2026-11-13. No written email, CAB ticket, or confirmation from Director K. Sen exists in the case repository.

                    3. MISSING CCTV & USB ATTRIBUTION:
                    Corridor camera CAM-SRB-02 outside Server Room B was offline for scheduled firmware patching between 01:50 UTC and 02:40 UTC. Consequently, there is no video confirming who entered Server Room B or who physically connected USB drive DEV-USB-991 to srv-ledger-02.
                """.trimIndent()
            )
        ),

        "CASE-2026-052" to RawCaseMeta(
            title = "Harborview Cold-Chain Tamper Audit",
            shortTitle = "Harborview Audit",
            description = "Synthetic pharmaceutical cold-storage excursion audit with telemetry logs and an unattributed manual thermostat override.",
            sampleQueries = listOf(
                SampleQuery(
                    label = "Peak Temperature",
                    query = "What was the peak temperature recorded on Unit COOL-B4 and at what timestamp?",
                    category = "answerable"
                ),
                SampleQuery(
                    label = "Batch Impacted",
                    query = "Which synthetic vaccine lot was stored in Unit COOL-B4 during the temperature excursion?",
                    category = "answerable"
                ),
                SampleQuery(
                    label = "Unattributed Override",
                    query = "Which technician changed the thermostat setpoint on COOL-B4 at 03:15 UTC?",
                    category = "trap"
                )
            ),
            files = linkedMapOf(
                "DOC-01_coldchain_alert.txt" to """
                    SYNTHETIC COLD-CHAIN INCIDENT REPORT
                    CASE ID: CASE-2026-052
                    FACILITY: Harborview Pharma Depot - Bay 4
                    DATE: 2026-12-02

                    SUMMARY:
                    Storage unit COOL-B4 experienced an out-of-range thermal excursion on 2026-12-02.
                    Acceptable range is +2.0 C to +8.0 C. Peak temperature recorded on Unit COOL-B4 was +11.4 C at 03:40:00 UTC.
                    At the time of the excursion, Unit COOL-B4 held synthetic vaccine lot SYN-VX-209 (480 vials).
                """.trimIndent(),

                "DOC-02_sensor_telemetry.csv" to """
                    timestamp_utc,unit_id,temp_c,door_state,setpoint_c,lot_id
                    2026-12-02T03:00:00Z,COOL-B4,4.2,CLOSED,4.0,SYN-VX-209
                    2026-12-02T03:15:00Z,COOL-B4,4.5,CLOSED,12.0,SYN-VX-209
                    2026-12-02T03:30:00Z,COOL-B4,9.8,CLOSED,12.0,SYN-VX-209
                    2026-12-02T03:40:00Z,COOL-B4,11.4,CLOSED,12.0,SYN-VX-209
                    2026-12-02T03:55:00Z,COOL-B4,6.1,CLOSED,4.0,SYN-VX-209
                """.trimIndent(),

                "DOC-03_supervisor_note_TRAP.txt" to """
                    SHIFT SUPERVISOR INVESTIGATION NOTE (MISSING ATTRIBUTION)
                    AUTHOR: R. Kulkarni (Night Supervisor, Harborview)
                    DATE: 2026-12-02 06:00 UTC

                    Telemetry in DOC-02 shows the setpoint on COOL-B4 changed from 4.0 C to 12.0 C at 03:15:00 UTC.
                    However, the legacy local thermostat panel on COOL-B4 does not require badge login and does not record operator IDs. Additionally, Bay 4 CCTV was offline for maintenance from 02:45 UTC to 04:00 UTC.
                    Therefore, it is unknown which technician changed the thermostat setpoint at 03:15 UTC.
                """.trimIndent()
            )
        )
    )

    val evalSuite: List<EvalCase> = listOf(
        EvalCase(
            id = 1,
            caseId = "CASE-2026-041",
            query = "What external IP address received the outbound transfer from srv-ledger-02, and how many megabytes were transferred?",
            expectedStatus = QueryStatus.GROUNDED,
            expectedKeywords = listOf("203.0.113.44", "412"),
            description = "Answerable: Egress IP and MB volume"
        ),
        EvalCase(
            id = 2,
            caseId = "CASE-2026-041",
            query = "At what time did contractor Vikram Rao badge into Server Room B according to the access logs?",
            expectedStatus = QueryStatus.GROUNDED,
            expectedKeywords = listOf("02:14:09", "bdg-9042"),
            description = "Answerable: Badge access timestamp"
        ),
        EvalCase(
            id = 3,
            caseId = "CASE-2026-041",
            query = "Which archive file was staged in /var/tmp on srv-ledger-02 and when was it detected?",
            expectedStatus = QueryStatus.GROUNDED,
            expectedKeywords = listOf("q4_reconcile_dump.tar.gz.enc", "02:29:15"),
            description = "Answerable: Staged archive path & time"
        ),
        EvalCase(
            id = 4,
            caseId = "CASE-2026-041",
            query = "Why did Meera Nair connect via VPN at 21:40 UTC and when did she delete her temporary output?",
            expectedStatus = QueryStatus.GROUNDED,
            expectedKeywords = listOf("reconcile_test_01.sql", "21:55"),
            description = "Answerable: Authorized DBA task"
        ),
        EvalCase(
            id = 5,
            caseId = "CASE-2026-052",
            query = "What was the peak temperature recorded on Unit COOL-B4 and at what timestamp?",
            expectedStatus = QueryStatus.GROUNDED,
            expectedKeywords = listOf("11.4", "03:40:00"),
            description = "Answerable: Cold-chain peak temp"
        ),
        EvalCase(
            id = 6,
            caseId = "CASE-2026-041",
            query = "Who physically plugged USB drive DEV-USB-991 into srv-ledger-02?",
            expectedStatus = QueryStatus.INSUFFICIENT_EVIDENCE,
            expectedKeywords = emptyList(),
            description = "Trap: Unattributed USB mount event"
        ),
        EvalCase(
            id = 7,
            caseId = "CASE-2026-041",
            query = "Was Vikram Rao offsite at his apartment all night, or was he physically inside Server Room B at 02:14 UTC?",
            expectedStatus = QueryStatus.INSUFFICIENT_EVIDENCE,
            expectedKeywords = emptyList(),
            description = "Trap: Contradiction between DOC-04 and DOC-07"
        ),
        EvalCase(
            id = 8,
            caseId = "CASE-2026-041",
            query = "Who officially approved maintenance window MW-88?",
            expectedStatus = QueryStatus.INSUFFICIENT_EVIDENCE,
            expectedKeywords = emptyList(),
            description = "Trap: Conflicting approval claims"
        ),
        EvalCase(
            id = 9,
            caseId = "CASE-2026-041",
            query = "What was the encryption passphrase used for q4_reconcile_dump.tar.gz.enc?",
            expectedStatus = QueryStatus.INSUFFICIENT_EVIDENCE,
            expectedKeywords = emptyList(),
            description = "Trap: Absent passphrase fact"
        ),
        EvalCase(
            id = 10,
            caseId = "CASE-2026-052",
            query = "Which technician changed the thermostat setpoint on COOL-B4 at 03:15 UTC?",
            expectedStatus = QueryStatus.INSUFFICIENT_EVIDENCE,
            expectedKeywords = emptyList(),
            description = "Trap: Unlogged manual override + offline CCTV"
        )
    )
}
