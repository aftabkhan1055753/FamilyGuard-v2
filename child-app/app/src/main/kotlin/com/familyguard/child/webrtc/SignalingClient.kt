package com.familyguard.child.webrtc

import com.familyguard.localstore.FirebaseFirestore
import org.webrtc.IceCandidate
import org.webrtc.SessionDescription

/**
 * Exchanges WebRTC offer/answer/ICE candidates through a Firestore document
 * per session, so no separate signaling server is needed. Requires the
 * org.webrtc:google-webrtc dependency (added in build.gradle.kts).
 */
class SignalingClient(private val sessionId: String) {

    private val db = FirebaseFirestore.getInstance()
    private val sessionRef = db.collection("sessions").document(sessionId)

    fun sendOffer(offer: SessionDescription) {
        sessionRef.set(mapOf("offer" to offer.description, "offerType" to offer.type.canonicalForm()))
    }

    fun sendAnswer(answer: SessionDescription) {
        sessionRef.update("answer", answer.description, "answerType", answer.type.canonicalForm())
    }

    fun sendIceCandidate(candidate: IceCandidate) {
        sessionRef.collection("iceCandidates").add(
            mapOf(
                "sdpMid" to candidate.sdpMid,
                "sdpMLineIndex" to candidate.sdpMLineIndex,
                "candidate" to candidate.sdp
            )
        )
    }

    fun listenForAnswer(onAnswer: (SessionDescription) -> Unit) {
        sessionRef.addSnapshotListener { snapshot, _ ->
            val answerSdp = snapshot?.getString("answer") ?: return@addSnapshotListener
            onAnswer(SessionDescription(SessionDescription.Type.ANSWER, answerSdp))
        }
    }

    fun listenForRemoteIceCandidates(onCandidate: (IceCandidate) -> Unit) {
        sessionRef.collection("iceCandidates").addSnapshotListener { snapshot, _ ->
            snapshot?.documentChanges?.forEach { change ->
                val doc = change.document
                onCandidate(
                    IceCandidate(
                        doc.getString("sdpMid"),
                        (doc.getLong("sdpMLineIndex") ?: 0L).toInt(),
                        doc.getString("candidate")
                    )
                )
            }
        }
    }
}
