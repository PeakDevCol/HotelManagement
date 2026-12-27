package com.peakdevcol.project.hotelmanagement.ui.preview

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** A landscape of two colors in PNG, so that the previews with a photo do not need a file. */
@OptIn(ExperimentalEncodingApi::class)
internal val previewPhoto: ByteArray by lazy { Base64.decode("iVBORw0KGgoAAAANSUhEUgAAA8AAAALQAQMAAABluYv3AAAABlBMVEWCtNxuglq/mADgAAAA0ElEQVR42u3NMQ0AAAgDsPk3DZkELp7WQBMAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAuJonYrFYLBaLxWKxWCwWi8VisVgsFovFYrFYLBaLxWKxWCwWi8VisVgsFovFYrFYLBaLxWKxWCwWi8VisVgsFovFYrFYLBaLxWKxWCwWi8VisVgsFovFYrFYLBaLxWKxWCwWi8VisVgsFovFYrFYLBaLxWKxWCwWi8VisVgsFovFYrFYLBaLawHTFdljv66clgAAAABJRU5ErkJggg==") }
