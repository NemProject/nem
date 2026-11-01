package org.nem.nis.controller.interceptors;

import jakarta.servlet.http.*;
import java.util.*;
import java.util.logging.Logger;
import org.nem.nis.NisIllegalStateException;
import org.nem.nis.service.BlockChainLastBlockLayer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * An interceptor that prevents access to most NIS functions while the block chain is loading.
 */
public class BlockLoadingInterceptor implements HandlerInterceptor {
	private static final Logger LOGGER = Logger.getLogger(BlockLoadingInterceptor.class.getName());

	private final BlockChainLastBlockLayer lastBlockLayer;
	private final List<String> ignoredApiPaths = Arrays.asList("/chain/height", "/status");

	/**
	 * Creates a new lock down interceptor.
	 *
	 * @param lastBlockLayer The last block layer.
	 */
	@Autowired
	public BlockLoadingInterceptor(final BlockChainLastBlockLayer lastBlockLayer) {
		this.lastBlockLayer = lastBlockLayer;
	}

	@Override
	public boolean preHandle(final HttpServletRequest request, final HttpServletResponse response, final Object handler) throws Exception {

		if (this.lastBlockLayer.isLoading()) {
			final String uri = request.getRequestURI();
			if (this.ignoredApiPaths.stream().anyMatch(uri::equalsIgnoreCase)) {
				return true;
			}

			final String message = String.format("Can't perform any actions until db is fully loaded; currently at height %s",
					this.lastBlockLayer.getLastBlockHeight());
			LOGGER.warning(message);
			throw new NisIllegalStateException(NisIllegalStateException.Reason.NIS_ILLEGAL_STATE_LOADING_CHAIN);
		}

		return true;
	}
}
