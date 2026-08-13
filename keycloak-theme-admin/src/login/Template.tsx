import { useEffect } from "react";
import DefaultTemplate from "keycloakify/login/Template";
import type { TemplateProps } from "keycloakify/login/TemplateProps";
import type { I18n } from "./i18n";
import type { KcContext } from "./KcContext";

/**
 * Keycloakify's Template sets `document.title` in an effect with an empty dependency
 * array, so it runs once on mount. Extra languages are loaded asynchronously, which
 * means the first render still resolves messages from the base (English) bundle: the
 * body re-renders in Vietnamese once the bundle arrives, but the tab title stays English.
 *
 * This wrapper re-applies the title whenever the resolved value changes. Child effects
 * run before parent effects, so the default template's one-shot assignment happens first
 * and this one overwrites it.
 */
export default function Template(props: TemplateProps<KcContext, I18n>) {
  const { kcContext, i18n, documentTitle } = props;
  const { realm } = kcContext;
  const title = documentTitle ?? i18n.msgStr("loginTitle", realm.displayName || realm.name);

  useEffect(() => {
    document.title = title;
  }, [title]);

  return <DefaultTemplate {...props} />;
}
