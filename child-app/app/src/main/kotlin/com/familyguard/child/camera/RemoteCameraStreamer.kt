package com.familyguard.child.camera

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.lifecycle.LifecycleOwner
import com.familyguard.localstore.FirebaseFirestore
import com.familyguard.child.webrtc.SignalingClient
import org.webrtc.*

/**
 * Streams the front or rear camera to the parent app over WebRTC.
 * Android 12+ always shows the green camera-in-use privacy indicator
 * while this is active - it cannot be hidden, by OS design.
 */
class RemoteCameraStreamer(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val sessionId: String
) {
    private val db = FirebaseFirestore.getInstance()
    private val signaling = SignalingClient(sessionId)
    private var peerConnectionFactory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var cameraProvider: ProcessCameraProvider? = null

    fun startStreaming(useFrontCamera: Boolean) {
        val eglBase = EglBase.create()
        peerConnectionFactory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
            .createPeerConnectionFactory()

        val videoSource = peerConnectionFactory!!.createVideoSource(false)
        bindCameraXToWebRtcSource(useFrontCamera, videoSource)

        val videoTrack = peerConnectionFactory!!.createVideoTrack("camera_track", videoSource)

        val rtcConfig = PeerConnection.RTCConfiguration(
            listOf(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer())
        )
        peerConnection = peerConnectionFactory!!.createPeerConnection(rtcConfig, NoopPeerObserver())
        peerConnection?.addTrack(videoTrack)

        peerConnection?.createOffer(object : SdpObserver {
            override fun onCreateSuccess(desc: SessionDescription) {
                peerConnection?.setLocalDescription(object : SdpObserver {
                    override fun onCreateSuccess(p0: SessionDescription?) {}
                    override fun onSetSuccess() {}
                    override fun onCreateFailure(p0: String?) {}
                    override fun onSetFailure(p0: String?) {}
                }, desc)
                signaling.sendOffer(desc)
            }
            override fun onCreateFailure(p0: String?) {}
            override fun onSetSuccess() {}
            override fun onSetFailure(p0: String?) {}
        }, MediaConstraints())

        signaling.listenForAnswer { answer ->
            peerConnection?.setRemoteDescription(object : SdpObserver {
                override fun onCreateSuccess(p0: SessionDescription?) {}
                override fun onSetSuccess() {}
                override fun onCreateFailure(p0: String?) {}
                override fun onSetFailure(p0: String?) {}
            }, answer)
        }
        signaling.listenForRemoteIceCandidates { candidate -> peerConnection?.addIceCandidate(candidate) }
    }

    /**
     * CameraX frames need to be converted to WebRTC's VideoFrame format and
     * pushed into videoSource.capturerObserver - this bridging step (an
     * ImageAnalysis.Analyzer that writes into a WebRTC CapturerObserver) is
     * the fiddly part and is left as a focused follow-up, since the exact
     * YUV/RGBA conversion code is easy to get subtly wrong.
     */
    private fun bindCameraXToWebRtcSource(useFrontCamera: Boolean, videoSource: VideoSource) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            cameraProvider = cameraProviderFuture.get()
            val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                           else CameraSelector.DEFAULT_BACK_CAMERA

            val analysis = ImageAnalysis.Builder().build()
            // analysis.setAnalyzer(executor) { imageProxy ->
            //     convert imageProxy -> WebRTC VideoFrame, push to videoSource.capturerObserver
            //     imageProxy.close()
            // }

            cameraProvider?.unbindAll()
            cameraProvider?.bindToLifecycle(lifecycleOwner, selector, analysis)
        }, androidx.core.content.ContextCompat.getMainExecutor(context))
    }

    fun switchCamera(useFrontCamera: Boolean) {
        stopStreaming()
        startStreaming(useFrontCamera)
    }

    fun stopStreaming() {
        peerConnection?.close()
        cameraProvider?.unbindAll()
    }
}

class NoopPeerObserver : PeerConnection.Observer {
    override fun onIceCandidate(p0: IceCandidate?) {}
    override fun onIceConnectionChange(p0: PeerConnection.IceConnectionState?) {}
    override fun onConnectionChange(p0: PeerConnection.PeerConnectionState?) {}
    override fun onSignalingChange(p0: PeerConnection.SignalingState?) {}
    override fun onIceConnectionReceivingChange(p0: Boolean) {}
    override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) {}
    override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) {}
    override fun onAddStream(p0: MediaStream?) {}
    override fun onRemoveStream(p0: MediaStream?) {}
    override fun onDataChannel(p0: DataChannel?) {}
    override fun onRenegotiationNeeded() {}
    override fun onAddTrack(p0: RtpReceiver?, p1: Array<out MediaStream>?) {}
}
