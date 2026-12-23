package com.familyguard.child.screen

import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import org.webrtc.*
import com.familyguard.child.webrtc.SignalingClient

/**
 * Captures the device screen via MediaProjection and publishes it as a
 * WebRTC video track. Android shows its own non-dismissible "casting/
 * recording screen" notification the moment MediaProjection starts -
 * this is an OS guarantee and cannot be suppressed from app code.
 */
class ScreenMirrorStreamer(
    private val context: Context,
    private val sessionId: String
) {
    private var mediaProjection: MediaProjection? = null
    private var peerConnection: PeerConnection? = null
    private lateinit var peerConnectionFactory: PeerConnectionFactory
    private val signaling = SignalingClient(sessionId)

    fun start(resultCode: Int, resultData: Intent, projectionManager: MediaProjectionManager) {
        mediaProjection = projectionManager.getMediaProjection(resultCode, resultData)

        val eglBase = EglBase.create()
        peerConnectionFactory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
            .createPeerConnectionFactory()

        val videoSource = peerConnectionFactory.createVideoSource(false)
        val surfaceHelper = SurfaceTextureHelper.create("ScreenCapture", eglBase.eglBaseContext)

        val capturer = object : VideoCapturer {
            override fun initialize(helper: SurfaceTextureHelper?, ctx: Context?, observer: CapturerObserver?) {}
            override fun startCapture(width: Int, height: Int, fps: Int) {
                mediaProjection?.createVirtualDisplay(
                    "FamilyGuardScreenCapture",
                    width, height, context.resources.displayMetrics.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC,
                    surfaceHelper.surfaceTexture?.let { android.view.Surface(it) },
                    null, null
                )
            }
            override fun stopCapture() {}
            override fun changeCaptureFormat(width: Int, height: Int, fps: Int) {}
            override fun dispose() { mediaProjection?.stop() }
            override fun isScreencast() = true
        }

        capturer.initialize(surfaceHelper, context, videoSource.capturerObserver)
        capturer.startCapture(1280, 720, 15)

        val videoTrack = peerConnectionFactory.createVideoTrack("screen_track", videoSource)

        val rtcConfig = PeerConnection.RTCConfiguration(
            listOf(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer())
        )
        peerConnection = peerConnectionFactory.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onIceCandidate(candidate: IceCandidate) { signaling.sendIceCandidate(candidate) }
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {}
            override fun onConnectionChange(state: PeerConnection.PeerConnectionState?) {}
            override fun onSignalingChange(p0: PeerConnection.SignalingState?) {}
            override fun onIceConnectionReceivingChange(p0: Boolean) {}
            override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) {}
            override fun onAddStream(p0: MediaStream?) {}
            override fun onRemoveStream(p0: MediaStream?) {}
            override fun onDataChannel(p0: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(p0: RtpReceiver?, p1: Array<out MediaStream>?) {}
        })

        peerConnection?.addTrack(videoTrack)
        createAndSendOffer()
        signaling.listenForRemoteIceCandidates { candidate -> peerConnection?.addIceCandidate(candidate) }
    }

    private fun createAndSendOffer() {
        val constraints = MediaConstraints()
        peerConnection?.createOffer(object : SdpObserver {
            override fun onCreateSuccess(desc: SessionDescription) {
                peerConnection?.setLocalDescription(SimpleSdpObserver(), desc)
                signaling.sendOffer(desc)
            }
            override fun onCreateFailure(error: String?) {}
            override fun onSetSuccess() {}
            override fun onSetFailure(p0: String?) {}
        }, constraints)

        signaling.listenForAnswer { answer ->
            peerConnection?.setRemoteDescription(SimpleSdpObserver(), answer)
        }
    }

    fun stop() {
        peerConnection?.close()
        mediaProjection?.stop()
    }
}

/** Minimal no-op SdpObserver for calls that don't need every callback handled. */
class SimpleSdpObserver : SdpObserver {
    override fun onCreateSuccess(p0: SessionDescription?) {}
    override fun onSetSuccess() {}
    override fun onCreateFailure(p0: String?) {}
    override fun onSetFailure(p0: String?) {}
}
