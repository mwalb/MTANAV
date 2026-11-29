import re

with open('frontend/composeApp/src/commonMain/kotlin/tz/mtanav/ui/screens/OwnerPortalScreen.kt', 'r') as f:
    content = f.read()

# Replace the method call in the switch statement
content = content.replace(
    'OwnerSection.Settings -> OwnerSettingsContent(onMessageChanged = onMessageChanged)',
    'OwnerSection.Settings -> OwnerSettingsContent(businessId = selectedBusiness?.id, repository = repository, onMessageChanged = onMessageChanged)'
)

# Extract the new content
with open('OwnerSettingsContent.kt', 'r') as f:
    new_content = f.read()

# Replace the entire OwnerSettingsContent function
pattern = re.compile(r'@Composable\s*private fun OwnerSettingsContent\(onMessageChanged: \(String\?\) -> Unit\) \{.*?(?=@Composable\s*private fun OwnerMessagesContent)', re.DOTALL)
content = re.sub(pattern, new_content, content)

with open('frontend/composeApp/src/commonMain/kotlin/tz/mtanav/ui/screens/OwnerPortalScreen.kt', 'w') as f:
    f.write(content)
