"""MkDocs hooks for the SIP Framework documentation (registered under `hooks` in the MkDocs config)."""

from datetime import date


def on_config(config, **kwargs):
    # Keeps the copyright notice current without a yearly edit: `{year}` becomes the year of the build.
    if config.copyright:
        config.copyright = config.copyright.replace("{year}", str(date.today().year))
    return config
