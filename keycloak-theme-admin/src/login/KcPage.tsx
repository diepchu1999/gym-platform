import { Suspense, lazy } from "react";
import DefaultPage from "keycloakify/login/DefaultPage";
import Template from "./Template";
import type { KcContext } from "./KcContext";
import { useI18n } from "./i18n";
import "./theme.css";

const UserProfileFormFields = lazy(() => import("keycloakify/login/UserProfileFormFields"));

export default function KcPage({ kcContext }: { kcContext: KcContext }) {
  const { i18n } = useI18n({ kcContext });
  return (
    <Suspense>
      <DefaultPage
        kcContext={kcContext}
        i18n={i18n}
        classes={{}}
        Template={Template}
        doUseDefaultCss
        UserProfileFormFields={UserProfileFormFields}
        doMakeUserConfirmPassword
      />
    </Suspense>
  );
}
